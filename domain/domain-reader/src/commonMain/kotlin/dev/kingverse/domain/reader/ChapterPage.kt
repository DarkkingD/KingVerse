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

/** Format d'archive/document reconnu pour l'import de fichiers locaux (05_Downloads.md-adjacent :
 * mêmes formats que les téléchargements permanents, mais fournis directement par l'utilisateur
 * plutôt que produits par le moteur de téléchargement). */
enum class LocalArchiveFormat { CBZ, CBR, PDF }

/** Référence vers les octets réels d'une page — jamais l'image elle-même en mémoire ici. */
sealed interface PageSource {
    data class LocalFile(val path: String) : PageSource
    data class Remote(val url: String) : PageSource

    /**
     * Page appartenant à un fichier local importé par l'utilisateur (CBZ/CBR/PDF) plutôt
     * qu'à une extension. [containerPath] est un chemin de fichier réel sur le disque de
     * l'appareil (jamais une `content://` Uri : la résolution SAF/permission se fait une
     * seule fois au moment de l'import, voir `LocalFilePicker` dans `data-reader`) ;
     * [pageIndex] identifie la page à l'intérieur de ce conteneur.
     */
    data class LocalArchive(
        val containerPath: String,
        val format: LocalArchiveFormat,
        val pageIndex: Int,
    ) : PageSource
}

/** Métadonnées légères d'un chapitre nécessaires au Reader Engine. */
data class ReaderChapter(
    val id: String,
    val mangaId: String,
    val chapterNumber: Double,
    val title: String?,
    val totalPages: Int,
)
