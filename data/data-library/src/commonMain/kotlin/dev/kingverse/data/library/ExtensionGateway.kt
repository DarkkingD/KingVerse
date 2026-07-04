package dev.kingverse.data.library

import dev.kingverse.domain.library.Manga

/**
 * Passerelle neutre entre `data-library` et le sandbox d'extensions (`data-extension`).
 *
 * Conformément à 00_Vision.md §8 et 14_Master_Prompt.md §4 : ce module cœur ne contient
 * et ne contiendra aucune implémentation de source concrète ni logique de scraping ciblant
 * un site nommé. L'implémentation réelle de cette interface est fournie par `data-extension`
 * via le sandbox décrit dans 06_Extensions.md et 09_Security.md.
 */
interface ExtensionGateway {
    suspend fun fetchManga(sourceId: String, mangaId: String): Manga
}

/**
 * Implémentation fixture de secours, **uniquement pour que le graphe Koin reste
 * résolvable** tant que `data-library` n'est pas câblé au sandbox d'extensions réel
 * (Phase 2, voir 13_Roadmap.md §3-4).
 *
 * Sans un binding pour [ExtensionGateway], la résolution de [MangaRepository] échouait
 * avec `NoDefinitionFoundException` dès le premier écran affiché (Bibliothèque) — un
 * crash immédiat au lancement de l'application. `refreshSeries()` n'est appelée nulle
 * part dans le flux UI actuel (la Bibliothèque n'utilise que `observeLibrary()` et
 * `addToLibrary()`) : cette implémentation échoue donc explicitement si jamais elle
 * était invoquée, plutôt que de retourner une donnée silencieusement incorrecte.
 */
class FixtureExtensionGateway : ExtensionGateway {
    override suspend fun fetchManga(sourceId: String, mangaId: String): Manga {
        throw UnsupportedOperationException(
            "Aucune extension réelle n'est encore câblée à data-library (Phase 2, " +
                "13_Roadmap.md §3-4) : refreshSeries() n'est pas utilisable pour l'instant.",
        )
    }
}
