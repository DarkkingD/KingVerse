package dev.kingverse.feature.search

import dev.kingverse.core.common.AppLanguage
import dev.kingverse.core.common.Localized

/** Chaînes de l'écran Recherche (i18n, 01_PRD.md §5) — voir le KDoc de [dev.kingverse.core.common.Localized]. */
object SearchStrings {
    val title = Localized("Recherche", "Search")
    val titleField = Localized("Titre de la série", "Series title")
    val allSources = Localized("Toutes", "All")
    val recentSearches = Localized("Recherches récentes", "Recent searches")
    val clear = Localized("Effacer", "Clear")
    val add = Localized("Ajouter", "Add")

    fun noResultsFor(language: AppLanguage, query: String): String = when (language) {
        AppLanguage.FR -> "Aucun résultat pour « $query »."
        AppLanguage.EN -> "No results for \"$query\"."
    }
}
