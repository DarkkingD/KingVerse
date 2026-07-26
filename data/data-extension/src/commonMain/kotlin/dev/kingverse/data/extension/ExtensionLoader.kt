package dev.kingverse.data.extension

import dev.kingverse.domain.extension.ApiVersionCompatibility
import dev.kingverse.domain.extension.CheckApiVersionCompatibilityUseCase
import dev.kingverse.domain.extension.Extension
import dev.kingverse.domain.extension.ExtensionStatus
import dev.kingverse.domain.extension.SignatureVerificationResult
import dev.kingverse.domain.extension.VerifyUpdateKeyPinningUseCase
import dev.kingverse.extensionsdk.ContentSource
import dev.kingverse.extensionsdk.ExtensionManifest
import dev.kingverse.extensionsdk.HttpResponse
import dev.kingverse.extensionsdk.Permission
import dev.kingverse.extensionsdk.SourceHttpClient

/**
 * Charge une extension dans le sandbox (06_Extensions.md §6) :
 * vérification de version d'API → instanciation avec un [SourceHttpClient] cloisonné
 * (permission gating + rate limiting) → enregistrement dans [ExtensionRegistry].
 *
 * Phase 1 (13_Roadmap.md §3) : [loadBundledReferenceExtension] charge l'extension de
 * référence en mode "bundled" (intégrée à l'application, donc intrinsèquement fiable) —
 * pas de vérification de signature pour celle-ci, son origine est déjà de confiance.
 *
 * [installFromRepository] implémente en revanche le pipeline complet de vérification
 * décrit en 06_Extensions.md §6 (*"Vérification de signature → Chargement en sandbox →
 * Validation du manifeste"*) et 09_Security.md §4 (épinglage de clé TOFU), prêt à être
 * appelé dès que le dépôt d'extensions existe (Phase 2, §8) — le téléchargement du
 * package lui-même reste hors périmètre ici, cette méthode part d'octets déjà reçus.
 *
 * L'isolation par classloader dédié (§4.1) reste hors périmètre : le sandbox actuel
 * applique déjà le permission gating, le rate limiting et désormais la vérification de
 * signature, sans encore l'isolation mémoire/processus complète.
 */
class ExtensionLoader(
    private val registry: ExtensionRegistry,
    private val checkApiVersionCompatibility: CheckApiVersionCompatibilityUseCase,
    private val signatureVerifier: PackageSignatureVerifier = PackageSignatureVerifier(),
    private val verifyUpdateKeyPinning: VerifyUpdateKeyPinningUseCase = VerifyUpdateKeyPinningUseCase(),
    // Fetch réseau réel utilisé par toute extension (bundlée, catalogue ou installée
    // manuellement). Par défaut un stub sans le moindre I/O — comportement historique
    // conservé pour les tests et les extensions de démonstration internes (dont la réponse
    // est de toute façon ignorée, voir ReferenceContentSource) ; `ExtensionDataModule`
    // fournit `ExtensionHttpClient::fetch` (core-network, Ktor) en production, seul point
    // par lequel une extension tierce installée manuellement peut effectivement atteindre
    // un serveur distant.
    private val httpFetch: suspend (url: String, headers: Map<String, String>) -> HttpResponse =
        { _, _ -> HttpResponse(statusCode = 0, body = "") },
) {

    /**
     * Charge l'extension de référence bundlée. Retourne les métadonnées à persister
     * (statut ACTIVE si chargée avec succès, ERROR sinon) — jamais d'exception non gérée,
     * conformément à 06_Extensions.md §7 ("Crash au chargement → Extension marquée ERROR").
     */
    fun loadBundledReferenceExtension(): Extension {
        val manifest = ExtensionManifest(
            id = "kingverse-reference",
            name = "KingVerse Reference Extension",
            version = "1.0.0",
            apiVersion = dev.kingverse.extensionsdk.ExtensionSdk.HOST_API_VERSION,
            permissions = setOf(Permission.NETWORK, Permission.STORAGE_CACHE_ONLY),
        )
        return buildAndRegister(manifest) { httpClient -> ReferenceContentSource(httpClient) }
    }

    /**
     * Charge et enregistre une extension provenant du catalogue (06_Extensions.md §6, §8) —
     * même pipeline de sandboxing (permission gating, rate limiting) que l'extension
     * bundlée, appelé une fois la signature du package déjà vérifiée avec succès par
     * [ExtensionCatalogRepositoryImpl] (vérification de signature séparée du chargement
     * en sandbox, cf. `installFromRepository`).
     */
    fun loadFromCatalog(manifest: ExtensionManifest, contentSourceFactory: (SourceHttpClient) -> ContentSource): Extension =
        buildAndRegister(manifest, contentSourceFactory)

    private fun buildAndRegister(
        manifest: ExtensionManifest,
        contentSourceFactory: (SourceHttpClient) -> ContentSource,
    ): Extension = when (checkApiVersionCompatibility(manifest.apiVersion)) {
        is ApiVersionCompatibility.Incompatible -> {
            Extension(
                id = manifest.id,
                name = manifest.name,
                version = manifest.version,
                apiVersion = manifest.apiVersion,
                permissions = manifest.permissions,
                status = ExtensionStatus.ERROR,
            )
        }
        ApiVersionCompatibility.Compatible -> {
            val permissionGate = PermissionGate(mapOf(manifest.id to manifest.permissions))
            val rateLimiter = RateLimiter(maxRequestsPerWindow = RATE_LIMIT_PER_WINDOW, windowDurationMillis = RATE_LIMIT_WINDOW_MS)
            val httpClient = HostSourceHttpClient(
                extensionId = manifest.id,
                permissionGate = permissionGate,
                rateLimiter = rateLimiter,
                nowProvider = { System.currentTimeMillis() },
                delegate = httpFetch,
            )
            val source = contentSourceFactory(httpClient)
            registry.register(source)

            Extension(
                id = manifest.id,
                name = manifest.name,
                version = manifest.version,
                apiVersion = manifest.apiVersion,
                permissions = manifest.permissions,
                status = ExtensionStatus.ACTIVE,
            )
        }
    }

    /**
     * Pipeline complet d'installation/mise à jour depuis un dépôt (06_Extensions.md §6,
     * 09_Security.md §4). Ne charge jamais l'extension dans le [registry] si la
     * signature est invalide ou si la clé diffère de celle épinglée — fail-safe par
     * défaut (09_Security.md §3).
     *
     * @param pinnedKeyFingerprint empreinte de la clé publique enregistrée lors de la
     *   précédente installation de cette extension, ou `null` en première installation.
     */
    fun installFromRepository(
        packagePayload: ByteArray,
        signatureBase64: String,
        publicKeyBase64: String,
        pinnedKeyFingerprint: String?,
    ): InstallResult {
        val isCryptographicallyValid = signatureVerifier.verify(packagePayload, signatureBase64, publicKeyBase64)
        val presentedFingerprint = signatureVerifier.fingerprint(publicKeyBase64)

        return when (
            val verification = verifyUpdateKeyPinning(pinnedKeyFingerprint, presentedFingerprint, isCryptographicallyValid)
        ) {
            is SignatureVerificationResult.InvalidSignature -> InstallResult.Rejected(
                reason = "La signature du package ne correspond pas à son contenu — installation bloquée.",
            )
            is SignatureVerificationResult.KeyMismatch -> InstallResult.Rejected(
                reason = "Ce package est signé par une clé différente de celle utilisée à l'installation initiale " +
                    "— installation bloquée pour éviter un remplacement malveillant.",
            )
            SignatureVerificationResult.Valid -> InstallResult.Accepted(newPinnedKeyFingerprint = presentedFingerprint)
        }
    }

    private companion object {
        const val RATE_LIMIT_PER_WINDOW = 10
        const val RATE_LIMIT_WINDOW_MS = 1000L
    }
}

/** Résultat du pipeline d'installation/mise à jour vérifiée (voir [ExtensionLoader.installFromRepository]). */
sealed interface InstallResult {
    data class Accepted(val newPinnedKeyFingerprint: String) : InstallResult
    data class Rejected(val reason: String) : InstallResult
}
