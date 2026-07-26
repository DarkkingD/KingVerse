package dev.kingverse.feature.library

import dev.kingverse.core.common.AppLanguage
import dev.kingverse.core.common.Localized
import dev.kingverse.domain.library.MangaStatus

/**
 * Chaînes de la feature Bibliothèque (Library/Collections/SeriesDetail, i18n,
 * 01_PRD.md §5) — voir le KDoc de [dev.kingverse.core.common.Localized].
 */
object LibraryStrings {
    val title = Localized("Bibliothèque", "Library")
    val search = Localized("Recherche", "Search")
    val collections = Localized("Collections", "Collections")
    val downloads = Localized("Téléchargements", "Downloads")
    val extensions = Localized("Extensions", "Extensions")
    val settings = Localized("Paramètres", "Settings")
    val checkNewChapters = Localized("Vérifier les nouveaux chapitres", "Check for new chapters")
    val importFile = Localized("Importer un fichier", "Import a file")
    val emptyLibraryMessage = Localized("Votre bibliothèque est vide pour le moment.", "Your library is empty for now.")
    val addDemoMangaToLibrary = Localized(
        "Ajouter la série de démonstration à la bibliothèque",
        "Add the demo series to the library",
    )
    val openDemoReader = Localized("Ouvrir le chapitre de démonstration", "Open the demo chapter")
    val enqueueDemoDownload = Localized("Télécharger le chapitre de démonstration", "Download the demo chapter")
    val sortAZ = Localized("A-Z", "A-Z")
    val sortRecentlyAdded = Localized("Récemment ajouté", "Recently added")
    val sortStatus = Localized("Statut", "Status")

    val newCollection = Localized("Nouvelle collection", "New collection")
    val create = Localized("Créer", "Create")
    val noCollectionsYet = Localized("Aucune collection pour le moment.", "No collections yet.")
    val addDemoMangaToCollection = Localized("Ajouter la série de démonstration", "Add the demo series")
    val collectionIsEmpty = Localized("Cette collection est vide.", "This collection is empty.")
    val loading = Localized("Chargement…", "Loading…")

    val seriesNotInLibrary = Localized(
        "Cette série n'est plus dans la bibliothèque.",
        "This series is no longer in the library.",
    )
    val noChaptersAvailable = Localized(
        "Aucun chapitre disponible pour cette série.",
        "No chapters available for this series.",
    )

    fun errorOccurred(language: AppLanguage, type: String): String = when (language) {
        AppLanguage.FR -> "Une erreur est survenue ($type)"
        AppLanguage.EN -> "An error occurred ($type)"
    }

    fun statusLabel(language: AppLanguage, status: MangaStatus): String = when (status) {
        MangaStatus.ONGOING -> Localized("En cours", "Ongoing")
        MangaStatus.COMPLETED -> Localized("Terminé", "Completed")
        MangaStatus.HIATUS -> Localized("En pause", "On hiatus")
        MangaStatus.UNKNOWN -> Localized("Statut inconnu", "Unknown status")
    }(language)
}
