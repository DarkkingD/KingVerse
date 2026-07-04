package dev.kingverse.domain.library

/**
 * Regroupement personnalisé de séries — 01_PRD.md §2 (glossaire) : *"Regroupement
 * personnalisé de séries (ex : 'À lire ce soir')"*, US-B2.
 */
data class Collection(
    val id: String,
    val name: String,
    val sortOrder: Int = 0,
)

/** Tag assignable librement à une série — US-B2. */
data class Tag(
    val id: String,
    val name: String,
)
