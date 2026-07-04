package dev.kingverse.domain.extension

/**
 * Politique de désactivation automatique après timeouts répétés (06_Extensions.md §7 :
 * *"Timeout répété (> 5 appels consécutifs) → désactivation temporaire automatique"*).
 *
 * Fonction pure, testée indépendamment du `PageLoader` ou de tout appel réseau réel.
 */
class ShouldAutoDisableUseCase {
    operator fun invoke(consecutiveTimeouts: Int): Boolean = consecutiveTimeouts > CONSECUTIVE_TIMEOUT_THRESHOLD

    private companion object {
        const val CONSECUTIVE_TIMEOUT_THRESHOLD = 5
    }
}
