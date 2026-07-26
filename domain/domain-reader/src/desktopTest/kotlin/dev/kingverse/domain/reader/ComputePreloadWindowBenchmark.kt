package dev.kingverse.domain.reader

import kotlin.test.Test

/**
 * Micro-benchmark JVM de [ComputePreloadWindowUseCase] (04_Reader.md §4) : appelé à
 * chaque changement de page pendant la lecture, doit rester de l'ordre de la
 * microseconde pour ne jamais introduire de latence perceptible au tap/scroll.
 * Exécuté via `:domain:domain-reader:desktopTest` (pas de device requis).
 */
class ComputePreloadWindowBenchmark {

    private val useCase = ComputePreloadWindowUseCase()
    private val settings = ReadingSettings(preloadAhead = 3, preloadBehind = 2)

    @Test
    fun `preload window computation stays well under 50 microseconds per call`() {
        val totalPages = 400
        val iterations = 50_000

        // Chauffe la JIT avant de mesurer (évite de compter la compilation à froid).
        repeat(2_000) { i -> useCase(currentIndex = i % totalPages, totalPages = totalPages, settings = settings) }

        val start = System.nanoTime()
        repeat(iterations) { i -> useCase(currentIndex = i % totalPages, totalPages = totalPages, settings = settings) }
        val elapsedNanos = System.nanoTime() - start

        val avgNanos = elapsedNanos.toDouble() / iterations
        println(
            "[benchmark] ComputePreloadWindowUseCase: $iterations appels en ${elapsedNanos / 1_000_000}ms " +
                "(moyenne ${"%.2f".format(avgNanos / 1_000)}µs/appel)",
        )

        // Seuil très large (50µs) : l'objectif n'est pas de traquer un micro-écart entre
        // deux runs, mais d'attraper une régression algorithmique grossière (ex. passage
        // accidentel d'un O(n) à un O(n²) sur totalPages).
        check(avgNanos < 50_000) {
            "ComputePreloadWindowUseCase a régressé : ${avgNanos / 1_000}µs/appel en moyenne (attendu < 50µs)"
        }
    }
}
