package dev.kingverse.data.extension

import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Vérification cryptographique réelle (pas de fixture simulée) : génère une vraie paire
 * de clés RSA, signe un payload, et vérifie que [PackageSignatureVerifier] accepte une
 * signature valide et rejette systématiquement toute altération (09_Security.md §3-4).
 */
class PackageSignatureVerifierTest {

    private val verifier = PackageSignatureVerifier()

    private fun generateKeyPairBase64(): Pair<String, String> {
        val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val publicKeyBase64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)
        val privateKeyBase64 = Base64.getEncoder().encodeToString(keyPair.private.encoded)
        return publicKeyBase64 to privateKeyBase64
    }

    private fun sign(payload: ByteArray, privateKeyBase64: String): String {
        val privateKeyBytes = Base64.getDecoder().decode(privateKeyBase64)
        val keySpec = java.security.spec.PKCS8EncodedKeySpec(privateKeyBytes)
        val privateKey = java.security.KeyFactory.getInstance("RSA").generatePrivate(keySpec)
        val signature = Signature.getInstance("SHA256withRSA")
        signature.initSign(privateKey)
        signature.update(payload)
        return Base64.getEncoder().encodeToString(signature.sign())
    }

    @Test
    fun `accepts a genuine signature produced by the matching private key`() {
        val (publicKey, privateKey) = generateKeyPairBase64()
        val payload = "extension-package-content-v1".encodeToByteArray()
        val signature = sign(payload, privateKey)

        assertTrue(verifier.verify(payload, signature, publicKey))
    }

    @Test
    fun `rejects a signature when the payload has been tampered with`() {
        val (publicKey, privateKey) = generateKeyPairBase64()
        val originalPayload = "extension-package-content-v1".encodeToByteArray()
        val signature = sign(originalPayload, privateKey)

        val tamperedPayload = "extension-package-content-v2-malicious".encodeToByteArray()

        assertFalse(verifier.verify(tamperedPayload, signature, publicKey))
    }

    @Test
    fun `rejects a signature verified against the wrong public key`() {
        val (_, privateKeyA) = generateKeyPairBase64()
        val (publicKeyB, _) = generateKeyPairBase64()
        val payload = "extension-package-content-v1".encodeToByteArray()
        val signature = sign(payload, privateKeyA)

        assertFalse(verifier.verify(payload, signature, publicKeyB))
    }

    @Test
    fun `rejects malformed base64 input instead of throwing`() {
        // Fail-safe par défaut (09_Security.md §3) : jamais d'exception non gérée.
        assertFalse(verifier.verify("payload".encodeToByteArray(), "not-valid-base64!!!", "also-not-valid!!!"))
    }

    @Test
    fun `fingerprint is stable for the same key and differs for different keys`() {
        val (publicKeyA, _) = generateKeyPairBase64()
        val (publicKeyB, _) = generateKeyPairBase64()

        assertTrue(verifier.fingerprint(publicKeyA) == verifier.fingerprint(publicKeyA))
        assertFalse(verifier.fingerprint(publicKeyA) == verifier.fingerprint(publicKeyB))
    }
}
