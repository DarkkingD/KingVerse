package dev.kingverse.domain.download

/**
 * Politique de nouvelle tentative par page (05_Downloads.md §4.3) :
 * *"retry automatique (3 tentatives, backoff exponentiel) par page"*.
 *
 * Fonction pure, testée indépendamment de tout I/O — `data-download` appelle ce
 * UseCase pour déterminer le délai avant chaque nouvelle tentative, et s'arrête
 * définitivement après le nombre maximal de tentatives.
 */
class ComputeRetryDelayUseCase(
    private val baseDelayMillis: Long = DEFAULT_BASE_DELAY_MS,
    private val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
) {
    /** Retourne le délai en ms avant la tentative [attemptNumber] (1-indexé), ou `null` si épuisé. */
    operator fun invoke(attemptNumber: Int): Long? {
        if (attemptNumber < 1 || attemptNumber > maxAttempts) return null
        // Backoff exponentiel : base * 2^(tentative-1) — 1ère retry immédiate-ish, puis x2, x4...
        return baseDelayMillis * (1L shl (attemptNumber - 1))
    }

    fun hasAttemptsRemaining(attemptNumber: Int): Boolean = attemptNumber <= maxAttempts

    private companion object {
        const val DEFAULT_BASE_DELAY_MS = 1000L
        const val DEFAULT_MAX_ATTEMPTS = 3
    }
}
