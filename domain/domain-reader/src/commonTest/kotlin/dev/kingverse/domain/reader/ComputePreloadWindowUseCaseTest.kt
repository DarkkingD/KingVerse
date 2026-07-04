package dev.kingverse.domain.reader

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Vérifie l'algorithme de fenêtre de préchargement (04_Reader.md §4) :
 * priorité courante > suivantes > précédentes, clamp des bords, coercition 1-5.
 */
class ComputePreloadWindowUseCaseTest {

    private val useCase = ComputePreloadWindowUseCase()

    @Test
    fun `default window prioritizes current then ahead then behind`() {
        val window = useCase(
            currentIndex = 5,
            totalPages = 20,
            settings = ReadingSettings(preloadAhead = 2, preloadBehind = 1),
        )

        // courante(5), suivantes(6,7), précédente la plus proche d'abord(4)
        assertEquals(listOf(5, 6, 7, 4), window.indicesByPriority)
    }

    @Test
    fun `window clamps at start of chapter`() {
        val window = useCase(
            currentIndex = 0,
            totalPages = 10,
            settings = ReadingSettings(preloadAhead = 2, preloadBehind = 1),
        )

        assertEquals(listOf(0, 1, 2), window.indicesByPriority)
    }

    @Test
    fun `window clamps at end of chapter`() {
        val window = useCase(
            currentIndex = 9,
            totalPages = 10,
            settings = ReadingSettings(preloadAhead = 2, preloadBehind = 1),
        )

        assertEquals(listOf(9, 8), window.indicesByPriority)
    }

    @Test
    fun `indices outside window are marked for cancellation`() {
        val window = useCase(
            currentIndex = 5,
            totalPages = 10,
            settings = ReadingSettings(preloadAhead = 1, preloadBehind = 1),
        )

        // fenêtre = {4,5,6} -> à annuler : 0,1,2,3,7,8,9
        assertEquals(listOf(0, 1, 2, 3, 7, 8, 9), window.indicesToCancel)
    }

    @Test
    fun `preload settings are coerced into the 1 to 5 range`() {
        val window = useCase(
            currentIndex = 10,
            totalPages = 30,
            settings = ReadingSettings(preloadAhead = 99, preloadBehind = 0),
        )

        // ahead coercé à 5 -> 11..15 ; behind coercé à 1 -> 9
        assertEquals(listOf(10, 11, 12, 13, 14, 15, 9), window.indicesByPriority)
    }

    @Test
    fun `throws on negative total pages`() {
        assertFailsWith<IllegalArgumentException> {
            useCase(currentIndex = 0, totalPages = -1, settings = ReadingSettings())
        }
    }
}
