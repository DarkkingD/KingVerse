package dev.kingverse.domain.download

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Vérifie le backoff exponentiel sur 3 tentatives max (05_Downloads.md §4.3). */
class ComputeRetryDelayUseCaseTest {

    private val useCase = ComputeRetryDelayUseCase(baseDelayMillis = 1000L, maxAttempts = 3)

    @Test
    fun `first attempt uses base delay`() {
        assertEquals(1000L, useCase(1))
    }

    @Test
    fun `delay doubles on each subsequent attempt`() {
        assertEquals(1000L, useCase(1))
        assertEquals(2000L, useCase(2))
        assertEquals(4000L, useCase(3))
    }

    @Test
    fun `returns null once attempts are exhausted`() {
        assertNull(useCase(4))
    }

    @Test
    fun `returns null for a non-positive attempt number`() {
        assertNull(useCase(0))
    }

    @Test
    fun `hasAttemptsRemaining reflects the configured max`() {
        assertTrue(useCase.hasAttemptsRemaining(3))
        assertFalse(useCase.hasAttemptsRemaining(4))
    }
}
