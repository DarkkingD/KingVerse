package dev.kingverse.domain.library

import kotlin.test.Test

/**
 * Micro-benchmark JVM de [SortLibraryEntriesUseCase] (US-B4) sur une bibliothèque de
 * taille réaliste-haute (5000 séries — très au-delà d'une bibliothèque personnelle
 * typique) : purement en mémoire (voir le KDoc de la use case), doit rester de l'ordre
 * de la milliseconde. Exécuté via `:domain:domain-library:desktopTest`.
 */
class SortLibraryEntriesBenchmark {

    private val useCase = SortLibraryEntriesUseCase()

    private val entries = (0 until 5_000).map { index ->
        LibraryEntry(
            manga = Manga(
                id = "manga-$index",
                sourceId = "source-${index % 10}",
                remoteId = "remote-$index",
                title = "Série ${(index * 2654435761L).toString(36)}",
                coverUrl = null,
                coverLocalPath = null,
                description = null,
                status = MangaStatus.entries[index % MangaStatus.entries.size],
                lastMetadataSync = 0L,
            ),
            addedAt = index.toLong(),
        )
    }

    @Test
    fun `sorting 5000 library entries stays well under 20 milliseconds`() {
        val iterations = 200

        repeat(20) { useCase(entries, LibrarySortOrder.TITLE_ASC) }

        val start = System.nanoTime()
        repeat(iterations) {
            useCase(entries, LibrarySortOrder.TITLE_ASC)
            useCase(entries, LibrarySortOrder.RECENTLY_ADDED)
            useCase(entries, LibrarySortOrder.STATUS)
        }
        val elapsedNanos = System.nanoTime() - start

        val avgMillis = (elapsedNanos.toDouble() / 1_000_000) / (iterations * 3)
        println(
            "[benchmark] SortLibraryEntriesUseCase: ${iterations * 3} tris de ${entries.size} entrées en " +
                "${elapsedNanos / 1_000_000}ms (moyenne ${"%.3f".format(avgMillis)}ms/tri)",
        )

        check(avgMillis < 20.0) {
            "SortLibraryEntriesUseCase a régressé : ${avgMillis}ms/tri en moyenne sur ${entries.size} entrées (attendu < 20ms)"
        }
    }
}
