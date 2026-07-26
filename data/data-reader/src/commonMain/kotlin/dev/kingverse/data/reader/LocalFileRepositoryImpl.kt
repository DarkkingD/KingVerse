package dev.kingverse.data.reader

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.LocalArchiveFormat
import dev.kingverse.domain.reader.LocalFileRepository
import dev.kingverse.domain.reader.PageSource
import dev.kingverse.domain.reader.ReaderChapter
import java.security.MessageDigest

private const val LOCAL_CHAPTER_PREFIX = "local:"

/**
 * Implémentation du contrat [LocalFileRepository] (04_Reader.md — import CBZ/CBR/PDF).
 * Délègue la sélection au [picker] fourni par la plateforme, le comptage/l'extraction de
 * pages à [LocalArchiveCodec] (CBZ/CBR, pur JVM) ou [LocalPdfRenderer] (PDF, `expect/actual`).
 */
class LocalFileRepositoryImpl(private val picker: LocalFilePicker) : LocalFileRepository {

    private val registry = LocalFileRegistry()

    override fun isLocalChapter(chapterId: String): Boolean = chapterId.startsWith(LOCAL_CHAPTER_PREFIX)

    override suspend fun pickAndOpenFile(): KvResult<ReaderChapter> = try {
        pickAndOpenFileUnsafe()
    } catch (c: kotlinx.coroutines.CancellationException) {
        throw c
    } catch (t: Throwable) {
        // Filet de sécurité : 02_Architecture.md §8 et le KDoc de KvResult sont formels,
        // aucune exception ne doit remonter non gérée jusqu'à l'UI. Sans ce catch-all, une
        // `SecurityException` SAF, un `OutOfMemoryError` sur un PDF trop lourd, ou tout
        // autre imprévu hors des `try/catch` déjà présents dans `LocalArchiveCodec`/
        // `LocalPdfRenderer` faisait planter l'application entière (coroutine non gérée
        // dans `composableScope.launch { }` côté `MainActivity`/`Main.kt`).
        KvResult.Failure(KvError.Unknown(message = "Import du fichier échoué : ${t.message}", cause = t))
    }

    private suspend fun pickAndOpenFileUnsafe(): KvResult<ReaderChapter> {
        val picked = picker.pickFile()
            ?: return KvResult.Failure(KvError.Unknown(message = "Sélection annulée par l'utilisateur"))

        val format = detectLocalArchiveFormat(picked.displayName)
            ?: return KvResult.Failure(
                KvError.ParsingError(message = "Format non reconnu : ${picked.displayName} (attendu .cbz/.cbr/.pdf)"),
            )

        val chapterId = LOCAL_CHAPTER_PREFIX + stableId(picked.path)

        // Déjà importé dans cette session : ne relit pas le fichier, juste retourne le
        // chapitre connu (l'utilisateur peut rouvrir la même série de démonstration
        // plusieurs fois sans repayer le coût d'inspection de l'archive).
        registry.get(chapterId)?.let { return KvResult.Success(it.chapter) }

        val pageEntryNames: List<String> = when (format) {
            LocalArchiveFormat.CBZ -> when (val result = LocalArchiveCodec.listCbzPageNames(picked.path)) {
                is KvResult.Success -> result.value
                is KvResult.Failure -> return result
            }
            LocalArchiveFormat.CBR -> when (val result = LocalArchiveCodec.listCbrPageNames(picked.path)) {
                is KvResult.Success -> result.value
                is KvResult.Failure -> return result
            }
            LocalArchiveFormat.PDF -> emptyList() // pages indexées numériquement, pas nommées
        }

        val totalPages = if (format == LocalArchiveFormat.PDF) {
            when (val result = LocalPdfRenderer.countPages(picked.path)) {
                is KvResult.Success -> result.value
                is KvResult.Failure -> return result
            }
        } else {
            pageEntryNames.size
        }

        if (totalPages == 0) {
            return KvResult.Failure(KvError.ParsingError(message = "Fichier sans page exploitable : ${picked.displayName}"))
        }

        val chapter = ReaderChapter(
            id = chapterId,
            mangaId = "local-manga:${stableId(picked.path)}",
            chapterNumber = 1.0,
            title = picked.displayName.substringBeforeLast('.'),
            totalPages = totalPages,
        )

        registry.register(
            LocalFileRegistry.LocalFileEntry(
                path = picked.path,
                format = format,
                pageEntryNames = pageEntryNames,
                chapter = chapter,
            ),
        )

        return KvResult.Success(chapter)
    }

    override suspend fun getChapter(chapterId: String): ReaderChapter? = registry.get(chapterId)?.chapter

    override suspend fun getPages(chapterId: String): List<ChapterPage> {
        val entry = registry.get(chapterId) ?: return emptyList()
        return (0 until entry.chapter.totalPages).map { index ->
            ChapterPage(
                chapterId = chapterId,
                index = index,
                source = PageSource.LocalArchive(
                    containerPath = entry.path,
                    format = entry.format,
                    pageIndex = index,
                ),
            )
        }
    }

    override suspend fun readPageBytes(chapterId: String, pageIndex: Int): KvResult<ByteArray> {
        val entry = registry.get(chapterId)
            ?: return KvResult.Failure(KvError.ParsingError(message = "Fichier local introuvable : $chapterId"))

        return when (entry.format) {
            LocalArchiveFormat.CBZ -> {
                val name = entry.pageEntryNames.getOrNull(pageIndex)
                    ?: return KvResult.Failure(KvError.ParsingError(message = "Page hors limites : $pageIndex"))
                LocalArchiveCodec.readCbzPageBytes(entry.path, name)
            }
            LocalArchiveFormat.CBR -> {
                val name = entry.pageEntryNames.getOrNull(pageIndex)
                    ?: return KvResult.Failure(KvError.ParsingError(message = "Page hors limites : $pageIndex"))
                LocalArchiveCodec.readCbrPageBytes(entry.path, name)
            }
            LocalArchiveFormat.PDF -> LocalPdfRenderer.renderPageToPng(entry.path, pageIndex)
        }
    }

    /** Identifiant stable et court dérivé du chemin, pour un `chapterId`/`mangaId` déterministes. */
    private fun stableId(path: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(path.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(16)
    }
}
