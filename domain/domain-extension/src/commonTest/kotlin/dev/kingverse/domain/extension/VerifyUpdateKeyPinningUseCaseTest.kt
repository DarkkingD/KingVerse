package dev.kingverse.domain.extension

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Vérifie la règle d'épinglage de clé TOFU (09_Security.md §4) : une signature
 * cryptographiquement invalide est TOUJOURS rejetée (fail-safe par défaut, §3), et une
 * mise à jour ne peut être acceptée que si elle est signée par la même clé que
 * l'installation initiale.
 */
class VerifyUpdateKeyPinningUseCaseTest {

    private val useCase = VerifyUpdateKeyPinningUseCase()

    @Test
    fun `first install with a valid signature pins the key`() {
        val result = useCase(
            pinnedKeyFingerprint = null,
            presentedKeyFingerprint = "key-A",
            signatureIsCryptographicallyValid = true,
        )

        assertEquals(SignatureVerificationResult.Valid, result)
    }

    @Test
    fun `update signed by the same pinned key is accepted`() {
        val result = useCase(
            pinnedKeyFingerprint = "key-A",
            presentedKeyFingerprint = "key-A",
            signatureIsCryptographicallyValid = true,
        )

        assertEquals(SignatureVerificationResult.Valid, result)
    }

    @Test
    fun `update signed by a different key is rejected even if cryptographically valid`() {
        val result = useCase(
            pinnedKeyFingerprint = "key-A",
            presentedKeyFingerprint = "key-B",
            signatureIsCryptographicallyValid = true,
        )

        assertEquals(SignatureVerificationResult.KeyMismatch("key-A", "key-B"), result)
    }

    @Test
    fun `cryptographically invalid signature is always rejected regardless of key`() {
        // Fail-safe par défaut (09_Security.md §3) : même sur une toute première
        // installation, une signature invalide ne doit jamais être acceptée.
        val result = useCase(
            pinnedKeyFingerprint = null,
            presentedKeyFingerprint = "key-A",
            signatureIsCryptographicallyValid = false,
        )

        assertEquals(SignatureVerificationResult.InvalidSignature, result)
    }
}
