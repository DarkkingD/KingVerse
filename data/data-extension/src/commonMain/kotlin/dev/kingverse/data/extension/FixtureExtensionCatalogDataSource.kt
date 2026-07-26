package dev.kingverse.data.extension

import dev.kingverse.domain.extension.CatalogEntry
import dev.kingverse.extensionsdk.ContentSource
import dev.kingverse.extensionsdk.ExtensionManifest
import dev.kingverse.extensionsdk.ExtensionSdk
import dev.kingverse.extensionsdk.Permission
import dev.kingverse.extensionsdk.SourceHttpClient
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Matériel de vérification pour un package du catalogue (09_Security.md §4) : le payload
 * signé, sa signature, et la clé publique du signataire.
 */
class PreparedCatalogPackage(val payload: ByteArray, val signatureBase64: String, val publicKeyBase64: String)

/**
 * Catalogue fixture d'extensions installables (06_Extensions.md §8) — une seule entrée
 * démonstrative, [SecondaryReferenceContentSource], signée avec une vraie paire de clés
 * RSA générée à la construction de ce data source. Aucun dépôt réseau réel n'existe
 * (00_Vision.md §8), mais le pipeline de vérification cryptographique qu'il alimente
 * (`ExtensionLoader.installFromRepository` puis `loadFromCatalog`) est intégralement réel.
 */
class FixtureExtensionCatalogDataSource {

    private val manifest = ExtensionManifest(
        id = "kingverse-reference-2",
        name = "KingVerse Reference Extension 2",
        version = "1.0.0",
        apiVersion = ExtensionSdk.HOST_API_VERSION,
        permissions = setOf(Permission.NETWORK, Permission.STORAGE_CACHE_ONLY),
    )

    private val packagePayload = "kingverse-reference-2-package-v${manifest.version}".encodeToByteArray()

    private val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()

    private val publicKeyBase64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)

    private val signatureBase64 = Signature.getInstance("SHA256withRSA").run {
        initSign(keyPair.private)
        update(packagePayload)
        Base64.getEncoder().encodeToString(sign())
    }

    fun observeCatalog(): Flow<List<CatalogEntry>> = flowOf(
        listOf(
            CatalogEntry(
                id = manifest.id,
                name = manifest.name,
                version = manifest.version,
                apiVersion = manifest.apiVersion,
                permissions = manifest.permissions,
                description = "Deuxième source de démonstration — l'installer donne à la " +
                    "Recherche multi-sources une seconde extension réelle à agréger.",
            ),
        ),
    )

    fun manifestFor(catalogEntryId: String): ExtensionManifest? = manifest.takeIf { it.id == catalogEntryId }

    fun preparedPackageFor(catalogEntryId: String): PreparedCatalogPackage? =
        if (catalogEntryId == manifest.id) {
            PreparedCatalogPackage(packagePayload, signatureBase64, publicKeyBase64)
        } else {
            null
        }

    fun contentSourceFactoryFor(catalogEntryId: String): ((SourceHttpClient) -> ContentSource)? =
        if (catalogEntryId == manifest.id) {
            { httpClient -> SecondaryReferenceContentSource(httpClient) }
        } else {
            null
        }
}
