package dev.kingverse.core.ui.navigation

/**
 * Routes de navigation partagées entre Android et Desktop (02_Architecture.md §6).
 * La navigation effective (back stack natif Android vs. gestion de fenêtre Desktop)
 * est implémentée par un adaptateur spécifique à chaque application, jamais ici.
 */
sealed interface Route {
    data object Library : Route
    data class SeriesDetail(val mangaId: String) : Route

    /**
     * [remainingChapterIds] permet le passage automatique au(x) chapitre(s) suivant(s)
     * en fin de lecture (US-C5, 04_Reader.md) : liste ordonnée des chapitres après
     * celui-ci, vide quand aucun "suivant" n'a de sens (chapitre de démonstration,
     * fichier local importé) ou pour le dernier chapitre d'une série.
     */
    data class Reader(val chapterId: String, val remainingChapterIds: List<String> = emptyList()) : Route
    data object Search : Route
    data object Extensions : Route
    data object Downloads : Route
    data object Collections : Route
    data object Settings : Route
}
