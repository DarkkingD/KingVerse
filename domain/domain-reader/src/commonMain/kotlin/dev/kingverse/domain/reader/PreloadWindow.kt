package dev.kingverse.domain.reader

/**
 * Calcule la fenêtre de préchargement glissante (04_Reader.md §4) :
 * priorité page courante > pages suivantes > pages précédentes, fenêtre par défaut
 * 2 en avant / 1 en arrière (configurable 1-5 via [ReadingSettings]).
 *
 * Fonction pure, testée indépendamment de tout I/O — la couche `data-reader` se charge
 * d'appeler [PageLoader.request] / [PageLoader.cancel] selon le résultat.
 */
class ComputePreloadWindowUseCase {

    operator fun invoke(
        currentIndex: Int,
        totalPages: Int,
        settings: ReadingSettings,
    ): PreloadWindow {
        require(totalPages >= 0) { "totalPages must not be negative" }
        val ahead = settings.preloadAhead.coerceIn(1, MAX_PRELOAD)
        val behind = settings.preloadBehind.coerceIn(1, MAX_PRELOAD)

        val lastIndex = totalPages - 1
        val aheadIndices = (currentIndex + 1..currentIndex + ahead).filter { it in 0..lastIndex }
        val behindIndices = (currentIndex - behind until currentIndex).filter { it in 0..lastIndex }

        // Ordre de priorité explicite (§4) : courante, puis suivantes, puis précédentes.
        val orderedByPriority = buildList {
            if (currentIndex in 0..lastIndex) add(currentIndex)
            addAll(aheadIndices)
            addAll(behindIndices.reversed()) // la page immédiatement précédente d'abord
        }

        val inWindow = (orderedByPriority).toSet()
        val toCancel = (0..lastIndex).filterNot { it in inWindow }

        return PreloadWindow(indicesByPriority = orderedByPriority, indicesToCancel = toCancel)
    }

    private companion object {
        const val MAX_PRELOAD = 5
    }
}

/**
 * Résultat du calcul de fenêtre : [indicesByPriority] doit être demandé dans cet ordre
 * exact à [PageLoader.request] ; [indicesToCancel] doit être annulé/libéré immédiatement
 * (04_Reader.md §4 : éviter de saturer la bande passante lors d'un changement rapide).
 */
data class PreloadWindow(
    val indicesByPriority: List<Int>,
    val indicesToCancel: List<Int>,
)
