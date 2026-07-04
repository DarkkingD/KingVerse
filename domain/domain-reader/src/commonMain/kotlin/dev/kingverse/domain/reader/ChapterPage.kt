package dev.kingverse.domain.reader

/** État de disponibilité d'une page individuelle — 04_Reader.md §9. */
enum class PageLoadStatus { NOT_LOADED, LOADING, READY, ERROR }

/**
 * Une page de chapitre, indépendante de son origine (fixture locale, téléchargement
 * permanent, ou extension). 04_Reader.md §3 : le Reader Engine ne sait jamais d'où vient
 * réellement l'image, seul le [PageSource] fourni par `data-reader` le sait.
 */
data class ChapterPage(
    val chapterId: String,
    val index: Int,
    val source: PageSource,
    val status: PageLoadStatus = PageLoadStatus.NOT_LOADED,
)

/** Référence vers les octets réels d'une page — jamais l'image elle-même en mémoire ici. */
sealed interface PageSource {
    data class LocalFile(val path: String) : PageSource
    data class Remote(val url: String) : PageSource
}

/** Métadonnées légères d'un chapitre nécessaires au Reader Engine. */
data class ReaderChapter(
    val id: String,
    val mangaId: String,
    val chapterNumber: Double,
    val title: String?,
    val totalPages: Int,
)
