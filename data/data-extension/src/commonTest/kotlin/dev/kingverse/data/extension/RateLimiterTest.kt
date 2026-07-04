package dev.kingverse.data.extension

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Vérifie la fenêtre glissante fixe du rate-limiter (06_Extensions.md §5). */
class RateLimiterTest {

    @Test
    fun `allows requests up to the limit within the window`() {
        val limiter = RateLimiter(maxRequestsPerWindow = 3, windowDurationMillis = 1000)

        assertTrue(limiter.tryAcquire(now = 0))
        assertTrue(limiter.tryAcquire(now = 100))
        assertTrue(limiter.tryAcquire(now = 200))
    }

    @Test
    fun `rejects requests beyond the limit within the window`() {
        val limiter = RateLimiter(maxRequestsPerWindow = 2, windowDurationMillis = 1000)

        assertTrue(limiter.tryAcquire(now = 0))
        assertTrue(limiter.tryAcquire(now = 100))
        assertFalse(limiter.tryAcquire(now = 200))
    }

    @Test
    fun `allows requests again once the window has elapsed`() {
        val limiter = RateLimiter(maxRequestsPerWindow = 1, windowDurationMillis = 1000)

        assertTrue(limiter.tryAcquire(now = 0))
        assertFalse(limiter.tryAcquire(now = 500))
        assertTrue(limiter.tryAcquire(now = 1500))
    }
}
