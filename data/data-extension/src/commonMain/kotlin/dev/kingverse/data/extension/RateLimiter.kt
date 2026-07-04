package dev.kingverse.data.extension

/**
 * Limiteur de débit par source, simple algorithme de fenêtre glissante fixe
 * (06_Extensions.md §5 : *"rate-limiting par source, évite qu'une extension mal codée ne
 * sature le réseau ou ne soit perçue comme abusive par un serveur tiers"*).
 *
 * Horloge injectée pour rester testable sans délai réel (`now` fourni par l'appelant
 * plutôt que lu depuis `System.currentTimeMillis()` directement dans cette classe).
 */
class RateLimiter(
    private val maxRequestsPerWindow: Int,
    private val windowDurationMillis: Long,
) {
    private val requestTimestamps = ArrayDeque<Long>()

    /** Retourne `true` si un appel est autorisé maintenant, et l'enregistre le cas échéant. */
    fun tryAcquire(now: Long): Boolean {
        while (requestTimestamps.isNotEmpty() && now - requestTimestamps.first() > windowDurationMillis) {
            requestTimestamps.removeFirst()
        }
        return if (requestTimestamps.size < maxRequestsPerWindow) {
            requestTimestamps.addLast(now)
            true
        } else {
            false
        }
    }
}
