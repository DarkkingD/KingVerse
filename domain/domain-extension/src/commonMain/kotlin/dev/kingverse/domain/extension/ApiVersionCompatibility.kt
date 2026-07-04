package dev.kingverse.domain.extension

/** Résultat du contrôle de compatibilité de version d'API (06_Extensions.md §3 et §7). */
sealed interface ApiVersionCompatibility {
    data object Compatible : ApiVersionCompatibility
    data class Incompatible(val hostSupportedRange: IntRange, val extensionApiVersion: Int) : ApiVersionCompatibility
}

/**
 * Vérifie qu'une extension déclare une `apiVersion` supportée par le host avant tout
 * chargement (06_Extensions.md §3 : *"le host refuse de charger une extension dont la
 * version d'API est incompatible... plutôt que de tenter un appel qui échouerait
 * silencieusement"*).
 *
 * Fonction pure, testée indépendamment de tout I/O — le `ExtensionLoader` de
 * `data-extension` appelle ce UseCase avant d'enregistrer une extension dans le registre.
 */
class CheckApiVersionCompatibilityUseCase(
    private val hostSupportedRange: IntRange,
) {
    operator fun invoke(extensionApiVersion: Int): ApiVersionCompatibility =
        if (extensionApiVersion in hostSupportedRange) {
            ApiVersionCompatibility.Compatible
        } else {
            ApiVersionCompatibility.Incompatible(hostSupportedRange, extensionApiVersion)
        }
}
