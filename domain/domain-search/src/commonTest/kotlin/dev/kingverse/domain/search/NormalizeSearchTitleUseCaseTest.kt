package dev.kingverse.domain.search

import kotlin.test.Test
import kotlin.test.assertEquals

/** Vérifie la normalisation de titre utilisée pour regrouper les doublons (US-A1). */
class NormalizeSearchTitleUseCaseTest {

    private val useCase = NormalizeSearchTitleUseCase()

    @Test
    fun `case differences are ignored`() {
        assertEquals(useCase("One Piece"), useCase("ONE PIECE"))
    }

    @Test
    fun `accents are ignored`() {
        assertEquals(useCase("Chroniques de Reference"), useCase("Chroniques de Référence"))
    }

    @Test
    fun `punctuation is ignored`() {
        assertEquals(useCase("Attack on Titan"), useCase("Attack on Titan!"))
    }

    @Test
    fun `extra whitespace is collapsed`() {
        assertEquals(useCase("Solo Leveling"), useCase("  Solo   Leveling  "))
    }

    @Test
    fun `different titles normalize differently`() {
        assertEquals(false, useCase("One Piece") == useCase("Two Piece"))
    }
}
