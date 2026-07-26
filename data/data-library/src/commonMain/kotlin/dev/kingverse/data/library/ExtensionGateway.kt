package dev.kingverse.data.library

import dev.kingverse.data.extension.ExtensionRegistry
import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.library.MangaStatus
import dev.kingverse.extensionsdk.SourceSeriesStatus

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
 * Implémentation réelle, branchée sur le [ExtensionRegistry] du sandbox d'extensions
 * (Phase 2, voir 13_Roadmap.md §3-4 — remplace l'ancienne `FixtureExtensionGateway` qui
 * échouait explicitement, faute de câblage). [mangaId] ici est l'identifiant *distant*
 * brut (`Manga.remoteId`), jamais l'identifiant composite local `Manga.id` — c'est celui
 * attendu par `ContentSource.getSeriesDetail`.
 */
class RegistryExtensionGateway(private val registry: ExtensionRegistry) : ExtensionGateway {
    override suspend fun fetchManga(sourceId: String, mangaId: String): Manga {
        val source = registry.get(sourceId)
            ?: error("Extension introuvable ou désactivée : $sourceId")
        val detail = source.getSeriesDetail(mangaId)
        return Manga(
            id = "$sourceId:$mangaId",
            sourceId = sourceId,
            remoteId = mangaId,
            title = detail.title,
            coverUrl = detail.coverUrl,
            coverLocalPath = null,
            description = detail.description,
            status = detail.status.toMangaStatus(),
            lastMetadataSync = System.currentTimeMillis(),
        )
    }
}

private fun SourceSeriesStatus.toMangaStatus(): MangaStatus = when (this) {
    SourceSeriesStatus.ONGOING -> MangaStatus.ONGOING
    SourceSeriesStatus.COMPLETED -> MangaStatus.COMPLETED
    SourceSeriesStatus.HIATUS -> MangaStatus.HIATUS
    SourceSeriesStatus.UNKNOWN -> MangaStatus.UNKNOWN
}
