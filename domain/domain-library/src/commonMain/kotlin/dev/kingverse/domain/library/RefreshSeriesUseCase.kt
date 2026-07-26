package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult

/**
 * Rafraîchit les métadonnées réelles d'une série (description, statut, couverture)
 * depuis son extension d'origine, puis les persiste en base (02_Architecture.md §3 :
 * offline-first, l'UI ne lit jamais directement l'extension).
 *
 * Utilisé par la fiche série (Route.SeriesDetail) une fois la série déjà présente dans
 * la bibliothèque locale (US-B1) — [sourceId]/[remoteSeriesId] proviennent respectivement
 * de [Manga.sourceId] et [Manga.remoteId] de l'entrée déjà ajoutée (jamais [Manga.id], qui
 * est l'identifiant composite local `"sourceId:remoteId"`).
 */
class RefreshSeriesUseCase(private val repository: MangaRepository) {
    suspend operator fun invoke(sourceId: String, remoteSeriesId: String): KvResult<Manga> =
        repository.refreshSeries(sourceId, remoteSeriesId)
}
