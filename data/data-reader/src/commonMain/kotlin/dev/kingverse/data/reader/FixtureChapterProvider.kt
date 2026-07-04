package dev.kingverse.data.reader

import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.PageSource
import dev.kingverse.domain.reader.ReaderChapter

/**
 * Fournisseur de chapitres de démonstration, utilisé tant que `data-extension` n'est pas
 * branché (Phase 2, voir `docs/13_Roadmap.md` §3 : "moteur du lecteur en mode page avec
 * des fixtures locales").
 *
 * Aucune donnée d'un site tiers nommé : les URLs pointent vers des images de test
 * publiques (placeholder), remplaçables sans impact sur le reste du moteur.
 */
class FixtureChapterProvider {

    private val fixtures: Map<String, FixtureChapter> = listOf(
        FixtureChapter(
            chapter = ReaderChapter(
                id = "fixture-ch-1",
                mangaId = "fixture-manga-1",
                chapterNumber = 1.0,
                title = "Chapitre de démonstration",
                totalPages = 12,
            ),
        ),
    ).associateBy { it.chapter.id }

    fun getChapter(chapterId: String): ReaderChapter? = fixtures[chapterId]?.chapter

    fun getPages(chapterId: String): List<ChapterPage> {
        val fixture = fixtures[chapterId] ?: return emptyList()
        return (0 until fixture.chapter.totalPages).map { index ->
            ChapterPage(
                chapterId = chapterId,
                index = index,
                source = PageSource.Remote(
                    url = "https://picsum.photos/seed/kingverse-$chapterId-$index/1200/1800",
                ),
            )
        }
    }

    private data class FixtureChapter(val chapter: ReaderChapter)
}
