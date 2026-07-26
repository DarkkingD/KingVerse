package dev.kingverse.data.library

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.data.extension.ExtensionRegistry
import dev.kingverse.domain.library.LibraryEntry
import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.library.MangaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/**
 * Implémentation du contrat [MangaRepository] (02_Architecture.md §4).
 *
 * Le réseau / les extensions ([extensionGateway]) n'alimentent jamais l'UI directement :
 * toute donnée distante transite par la base locale ([localDataSource]) avant d'être lue,
 * garantissant l'offline-first strict défini dans 02_Architecture.md §3.
 */
class MangaRepositoryImpl(
    private val localDataSource: MangaLocalDataSource,
    private val extensionGateway: ExtensionGateway,
    private val extensionRegistry: ExtensionRegistry,
) : MangaRepository {

    override fun observeLibrary(): Flow<List<LibraryEntry>> =
        localDataSource.observeLibrary()

    override suspend fun refreshSeries(sourceId: String, mangaId: String): KvResult<Manga> =
        try {
            val remote = extensionGateway.fetchManga(sourceId, mangaId)
            localDataSource.upsert(remote, addedAt = System.currentTimeMillis())
            KvResult.Success(remote)
        } catch (t: Throwable) {
            KvResult.Failure(
                KvError.ExtensionError(
                    message = t.message ?: "Failed to refresh series from extension",
                    extensionId = sourceId,
                    cause = t,
                ),
            )
        }

    override suspend fun addToLibrary(manga: Manga): KvResult<Unit> =
        try {
            localDataSource.upsert(manga, addedAt = System.currentTimeMillis())
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to add to library", cause = t))
        }

    override suspend fun removeFromLibrary(mangaId: String): KvResult<Unit> =
        try {
            localDataSource.remove(mangaId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to remove from library", cause = t))
        }

    override suspend fun checkForNewChapters(mangaId: String, sourceId: String, remoteSeriesId: String): KvResult<Int> {
        val source = extensionRegistry.get(sourceId)
            ?: return KvResult.Failure(
                KvError.ExtensionError(message = "Extension introuvable ou désactivée : $sourceId", extensionId = sourceId),
            )
        return try {
            val remoteChapterCount = source.getChapterList(remoteSeriesId).size
            val previouslyKnown = localDataSource.selectKnownChapterCount(mangaId)
            val newChapters = (remoteChapterCount - previouslyKnown).coerceAtLeast(0)
            if (newChapters > 0) {
                localDataSource.updateChapterCheckResult(mangaId, knownChapterCount = remoteChapterCount, newChaptersCount = newChapters)
            }
            KvResult.Success(newChapters)
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            KvResult.Failure(
                KvError.ExtensionError(
                    message = t.message ?: "Échec de la vérification des nouveaux chapitres",
                    extensionId = sourceId,
                    cause = t,
                ),
            )
        }
    }

    override suspend fun markNewChaptersSeen(mangaId: String): KvResult<Unit> =
        try {
            localDataSource.markNewChaptersSeen(mangaId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to mark new chapters as seen", cause = t))
        }
}
