package dev.kingverse.domain.reader

/**
 * Progression de lecture d'un chapitre — schéma exact défini en 04_Reader.md §7
 * et persisté via la table `reading_progress` (07_Database.md §3.4).
 */
data class ReadingProgress(
    val chapterId: String,
    val pageIndex: Int,
    /** Non nul uniquement en mode webtoon (04_Reader.md §7). */
    val scrollOffsetRatio: Float?,
    val updatedAtMillis: Long,
)
