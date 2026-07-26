package dev.kingverse.data.reader

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Rendu PDF Android via l'API native `android.graphics.pdf.PdfRenderer` (API 21+, bien
 * en dessous du `minSdk = 26` du projet) — aucune dépendance tierce nécessaire.
 *
 * Chaque page est rendue à une résolution fixe raisonnable pour de la lecture manga/BD
 * (~2x la taille de page PDF déclarée) puis encodée en PNG, pour rester dans le même
 * format `ByteArray` que les pages CBZ/CBR.
 */
actual object LocalPdfRenderer {
    private const val RENDER_SCALE = 2

    actual suspend fun countPages(path: String): KvResult<Int> = withContext(Dispatchers.IO) {
        try {
            openRenderer(path).use { renderer -> KvResult.Success(renderer.pageCount) }
        } catch (t: Throwable) {
            KvResult.Failure(KvError.ParsingError(message = "PDF illisible : ${t.message}", cause = t))
        }
    }

    actual suspend fun renderPageToPng(path: String, pageIndex: Int): KvResult<ByteArray> =
        withContext(Dispatchers.IO) {
            try {
                openRenderer(path).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) {
                        return@withContext KvResult.Failure(
                            KvError.ParsingError(message = "Page PDF hors limites : $pageIndex"),
                        )
                    }
                    renderer.openPage(pageIndex).use { page ->
                        val bitmap = Bitmap.createBitmap(
                            page.width * RENDER_SCALE,
                            page.height * RENDER_SCALE,
                            Bitmap.Config.ARGB_8888,
                        )
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val output = ByteArrayOutputStream()
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                        bitmap.recycle()
                        KvResult.Success(output.toByteArray())
                    }
                }
            } catch (t: Throwable) {
                KvResult.Failure(KvError.ParsingError(message = "Rendu de page PDF échoué : ${t.message}", cause = t))
            }
        }

    private fun openRenderer(path: String): PdfRenderer {
        val descriptor = ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY)
        return PdfRenderer(descriptor)
    }
}
