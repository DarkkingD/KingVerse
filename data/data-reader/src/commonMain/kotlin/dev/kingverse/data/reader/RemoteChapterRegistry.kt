package dev.kingverse.data.reader

import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.ReaderChapter

/**
 * Cache en mémoire, à l'échelle de la session, des chapitres/pages récupérés depuis une
 * extension réelle (Phase 2, 13_Roadmap.md §3-4) — même principe pragmatique que
 * [LocalFileRegistry] pour les fichiers locaux : pas de persistance en base, un
 * redémarrage de l'app oblige à rouvrir la fiche série pour recharger la liste des
 * chapitres avant de pouvoir rouvrir un chapitre précis par son id.
 *
 * [ReaderChapter.totalPages] n'est connu qu'une fois les pages effectivement chargées
 * (`ContentSource.getChapterList` ne le fournit pas) : [chapters] porte donc des
 * métadonnées avec `totalPages = 0` tant que [cachePages] n'a pas été appelé pour ce
 * chapitre.
 */
class RemoteChapterRegistry {
    private val chapters = mutableMapOf<String, ReaderChapter>()
    private val pages = mutableMapOf<String, List<ChapterPage>>()

    fun register(chapter: ReaderChapter) {
        chapters[chapter.id] = chapter
    }

    fun get(chapterId: String): ReaderChapter? = chapters[chapterId]

    fun cachedPages(chapterId: String): List<ChapterPage>? = pages[chapterId]

    fun cachePages(chapterId: String, chapterPages: List<ChapterPage>) {
        pages[chapterId] = chapterPages
    }
}
