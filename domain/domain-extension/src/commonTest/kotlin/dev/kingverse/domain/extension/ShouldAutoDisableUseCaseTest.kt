package dev.kingverse.domain.extension

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Vérifie le seuil exact de désactivation automatique (06_Extensions.md §7 : ">5 appels consécutifs"). */
class ShouldAutoDisableUseCaseTest {

    private val useCase = ShouldAutoDisableUseCase()

    @Test
    fun `does not disable at exactly the threshold`() {
        assertFalse(useCase(5))
    }

    @Test
    fun `disables just above the threshold`() {
        assertTrue(useCase(6))
    }

    @Test
    fun `does not disable well below the threshold`() {
        assertFalse(useCase(1))
    }

    @Test
    fun `does not disable at zero`() {
        assertFalse(useCase(0))
    }
}
