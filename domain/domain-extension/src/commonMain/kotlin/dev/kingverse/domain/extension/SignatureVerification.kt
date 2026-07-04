package dev.kingverse.domain.extension

/**
 * Résultat de la vérification de signature d'un package d'extension
 * (09_Security.md §4 : *"Le host vérifie la signature avant tout chargement ; un échec
 * de vérification bloque l'installation avec message explicite"*).
 */
sealed interface SignatureVerificationResult {
    data object Valid : SignatureVerificationResult
    data object InvalidSignature : SignatureVerificationResult

    /**
     * La clé publique présentée diffère de celle épinglée lors de l'installation initiale
     * (09_Security.md §4 : *"Les mises à jour doivent être signées par la même clé que la
     * version initialement installée, évite un remplacement malveillant via un dépôt
     * compromis"*).
     */
    data class KeyMismatch(val pinnedKeyFingerprint: String, val presentedKeyFingerprint: String) :
        SignatureVerificationResult
}

/**
 * Applique la règle d'épinglage de clé (TOFU — *Trust On First Use*) sur les mises à
 * jour d'extension (09_Security.md §4). Fonction pure, testée indépendamment de toute
 * cryptographie réelle — la vérification cryptographique elle-même (signature RSA sur
 * le contenu du package) est déléguée à `PackageSignatureVerifier` dans `data-extension`,
 * en amont de l'appel à ce UseCase.
 */
class VerifyUpdateKeyPinningUseCase {
    /**
     * @param pinnedKeyFingerprint empreinte de la clé publique enregistrée lors de la
     *   première installation, ou `null` s'il s'agit d'une toute première installation.
     * @param presentedKeyFingerprint empreinte de la clé publique du package en cours
     *   de vérification (extraite de son manifeste, §4.2).
     * @param signatureIsCryptographicallyValid résultat de la vérification RSA réelle,
     *   déjà effectuée par `PackageSignatureVerifier` avant l'appel à ce UseCase.
     */
    operator fun invoke(
        pinnedKeyFingerprint: String?,
        presentedKeyFingerprint: String,
        signatureIsCryptographicallyValid: Boolean,
    ): SignatureVerificationResult = when {
        !signatureIsCryptographicallyValid -> SignatureVerificationResult.InvalidSignature
        pinnedKeyFingerprint == null -> SignatureVerificationResult.Valid // première installation : on épingle
        pinnedKeyFingerprint != presentedKeyFingerprint ->
            SignatureVerificationResult.KeyMismatch(pinnedKeyFingerprint, presentedKeyFingerprint)
        else -> SignatureVerificationResult.Valid
    }
}
