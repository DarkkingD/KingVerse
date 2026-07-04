package dev.kingverse.domain.extension

import kotlin.test.Test
import kotlin.test.assertEquals

/** Vérifie le refus de chargement en cas d'incompatibilité de version d'API (06_Extensions.md §3, §7). */
class CheckApiVersionCompatibilityUseCaseTest {

    private val useCase = CheckApiVersionCompatibilityUseCase(hostSupportedRange = 3..3)

    @Test
    fun `matching api version is compatible`() {
        assertEquals(ApiVersionCompatibility.Compatible, useCase(3))
    }

    @Test
    fun `older api version is incompatible`() {
        val result = useCase(2)
        assertEquals(ApiVersionCompatibility.Incompatible(3..3, 2), result)
    }

    @Test
    fun `newer api version is incompatible`() {
        val result = useCase(4)
        assertEquals(ApiVersionCompatibility.Incompatible(3..3, 4), result)
    }

    @Test
    fun `wider host range accepts multiple versions`() {
        val wideUseCase = CheckApiVersionCompatibilityUseCase(hostSupportedRange = 2..3)

        assertEquals(ApiVersionCompatibility.Compatible, wideUseCase(2))
        assertEquals(ApiVersionCompatibility.Compatible, wideUseCase(3))
        assertEquals(ApiVersionCompatibility.Incompatible(2..3, 1), wideUseCase(1))
    }
}
