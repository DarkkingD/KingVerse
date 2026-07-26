package dev.kingverse.domain.library

/** Statut de publication d'une série, tel que normalisé depuis les extensions. */
enum class MangaStatus { ONGOING, COMPLETED, HIATUS, UNKNOWN }

/**
 * Entité métier pure représentant une série (manga, webtoon, BD...).
 * Ne porte aucune dépendance vers la couche de persistance (07_Database.md §6 :
 * jamais d'image binaire ici, uniquement des références).
 */
data class Manga(
    val id: String,
    val sourceId: String,
    val remoteId: String,
    val title: String,
    val coverUrl: String?,
    val coverLocalPath: String?,
    val description: String?,
    val status: MangaStatus,
    val lastMetadataSync: Long,
)

/** Entrée de bibliothèque : présence d'un [Manga] dans la bibliothèque locale de l'utilisateur. */
data class LibraryEntry(
    val manga: Manga,
    val addedAt: Long,
    val notifyNewChapters: Boolean = true,
    val autoDownload: Boolean = false,
    /** Badge "nouveaux chapitres" (US-B3) — voir [CheckForNewChaptersUseCase]. */
    val newChaptersCount: Int = 0,
)
