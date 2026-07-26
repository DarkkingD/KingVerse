package dev.kingverse.data.reader

import com.github.junrar.Archive
import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import java.io.File
import java.util.zip.ZipFile

private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

/**
 * Extraction de pages CBZ/CBR — code 100% JVM pur (`java.util.zip` pour CBZ, `junrar`
 * pour CBR), identique sur Android et Desktop : aucun `expect/actual` nécessaire ici,
 * contrairement au sélecteur de fichier et au rendu PDF qui dépendent réellement de
 * l'API plateforme.
 *
 * `junrar` ne décode que le format RAR4 (pas RAR5, plus récent) — limite connue et
 * documentée du seul décodeur RAR pur-Java disponible sans binaire natif, déjà acceptée
 * par des lecteurs équivalents (Tachiyomi/Mihon utilisent la même bibliothèque pour
 * cette même raison).
 */
object LocalArchiveCodec {

    /** Noms d'entrées image, triés dans l'ordre de lecture (tri naturel : "2.jpg" < "10.jpg"). */
    fun listCbzPageNames(path: String): KvResult<List<String>> = try {
        ZipFile(File(path)).use { zip ->
            val names = zip.entries().asSequence()
                .filter { !it.isDirectory && it.name.substringAfterLast('.', "").lowercase() in IMAGE_EXTENSIONS }
                .map { it.name }
                .sortedWith(naturalOrderComparator)
                .toList()
            if (names.isEmpty()) {
                KvResult.Failure(KvError.ParsingError(message = "Archive CBZ sans page image : $path"))
            } else {
                KvResult.Success(names)
            }
        }
    } catch (t: Throwable) {
        KvResult.Failure(KvError.ParsingError(message = "Archive CBZ illisible : ${t.message}", cause = t))
    }

    fun readCbzPageBytes(path: String, entryName: String): KvResult<ByteArray> = try {
        ZipFile(File(path)).use { zip ->
            val entry = zip.getEntry(entryName)
                ?: return KvResult.Failure(KvError.ParsingError(message = "Page introuvable dans l'archive : $entryName"))
            KvResult.Success(zip.getInputStream(entry).use { it.readBytes() })
        }
    } catch (t: Throwable) {
        KvResult.Failure(KvError.ParsingError(message = "Lecture de page CBZ échouée : ${t.message}", cause = t))
    }

    /** Noms d'entrées image d'une archive RAR4, triés dans l'ordre de lecture. */
    fun listCbrPageNames(path: String): KvResult<List<String>> = try {
        Archive(File(path)).use { archive ->
            val names = archive.fileHeaders
                .filter { !it.isDirectory && it.fileNameString.substringAfterLast('.', "").lowercase() in IMAGE_EXTENSIONS }
                .map { it.fileNameString }
                .sortedWith(naturalOrderComparator)
            if (names.isEmpty()) {
                KvResult.Failure(KvError.ParsingError(message = "Archive CBR sans page image : $path"))
            } else {
                KvResult.Success(names)
            }
        }
    } catch (t: Throwable) {
        KvResult.Failure(
            KvError.ParsingError(
                message = "Archive CBR illisible (RAR5 non supporté) : ${t.message}",
                cause = t,
            ),
        )
    }

    fun readCbrPageBytes(path: String, entryName: String): KvResult<ByteArray> = try {
        Archive(File(path)).use { archive ->
            val header = archive.fileHeaders.firstOrNull { it.fileNameString == entryName }
                ?: return KvResult.Failure(KvError.ParsingError(message = "Page introuvable dans l'archive : $entryName"))
            val output = java.io.ByteArrayOutputStream()
            archive.extractFile(header, output)
            KvResult.Success(output.toByteArray())
        }
    } catch (t: Throwable) {
        KvResult.Failure(KvError.ParsingError(message = "Lecture de page CBR échouée : ${t.message}", cause = t))
    }

    /**
     * Tri "naturel" : compare les segments numériques comme des nombres plutôt que
     * lexicographiquement, pour que "page2.jpg" précède bien "page10.jpg". Nécessaire
     * car de nombreux scans/scans de webtoon ne remplissent pas les numéros de zéros
     * (pas de "page02.jpg", juste "page2.jpg").
     */
    private val naturalOrderComparator = Comparator<String> { a, b ->
        val aParts = splitNumeric(a)
        val bParts = splitNumeric(b)
        val size = minOf(aParts.size, bParts.size)
        for (i in 0 until size) {
            val cmp = if (aParts[i].first != null && bParts[i].first != null) {
                aParts[i].first!!.compareTo(bParts[i].first!!)
            } else {
                aParts[i].second.compareTo(bParts[i].second)
            }
            if (cmp != 0) return@Comparator cmp
        }
        aParts.size - bParts.size
    }

    private fun splitNumeric(value: String): List<Pair<Long?, String>> {
        val regex = Regex("\\d+|\\D+")
        return regex.findAll(value).map { match ->
            match.value.toLongOrNull() to match.value
        }.toList()
    }
}
