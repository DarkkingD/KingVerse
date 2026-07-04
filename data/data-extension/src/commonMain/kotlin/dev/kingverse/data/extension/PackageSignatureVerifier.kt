package dev.kingverse.data.extension

import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Vérification cryptographique réelle de la signature d'un package d'extension
 * (09_Security.md §4). Implémentation en `commonMain` — et non `expect`/`actual` par
 * plateforme — car `java.security.*` fait partie de la bibliothèque standard de la JVM,
 * disponible aussi bien sur la cible `androidTarget()` que sur `jvm("desktop")` : ce
 * projet ne ciblant que ces deux plateformes JVM, aucune indirection multiplateforme
 * n'est nécessaire ici (contrairement à `DatabaseDriverFactory`, où le driver diffère
 * réellement entre Android et Desktop).
 *
 * Algorithme : RSA/SHA-256, clé publique encodée X.509, le tout en Base64 — choix
 * standard, supporté nativement sans dépendance tierce sur les deux plateformes.
 */
class PackageSignatureVerifier {

    /** Vérifie que [signatureBase64] correspond bien à [payload] pour la clé [publicKeyBase64]. */
    fun verify(payload: ByteArray, signatureBase64: String, publicKeyBase64: String): Boolean =
        try {
            val publicKey = decodePublicKey(publicKeyBase64)
            val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
            signature.initVerify(publicKey)
            signature.update(payload)
            signature.verify(Base64.getDecoder().decode(signatureBase64))
        } catch (t: Throwable) {
            // Fail-safe par défaut (09_Security.md §3) : toute erreur de parsing/format
            // est traitée comme un échec de vérification, jamais comme un succès implicite.
            false
        }

    /** Empreinte stable de la clé publique, utilisée pour l'épinglage TOFU (§4). */
    fun fingerprint(publicKeyBase64: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(publicKeyBase64.encodeToByteArray())
        return Base64.getEncoder().encodeToString(digest)
    }

    private fun decodePublicKey(publicKeyBase64: String): PublicKey {
        val keyBytes = Base64.getDecoder().decode(publicKeyBase64)
        val keySpec = X509EncodedKeySpec(keyBytes)
        return KeyFactory.getInstance(KEY_ALGORITHM).generatePublic(keySpec)
    }

    private companion object {
        const val SIGNATURE_ALGORITHM = "SHA256withRSA"
        const val KEY_ALGORITHM = "RSA"
    }
}
