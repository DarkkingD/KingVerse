package dev.kingverse.data.reader

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.pdfbox.Loader
import org.apache.pdfbox.rendering.PDFRenderer
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO

/**
 * Rendu PDF Desktop via Apache PDFBox — aucun équivalent `android.graphics.pdf.PdfRenderer`
 * n'existe dans le JDK, PDFBox est le choix standard pur-Java pour ce besoin (licence
 * Apache 2.0, pas de binaire natif).
 */
actual object LocalPdfRenderer {
    private const val RENDER_DPI = 150f

    actual suspend fun countPages(path: String): KvResult<Int> = withContext(Dispatchers.IO) {
        try {
            Loader.loadPDF(File(path)).use { document -> KvResult.Success(document.numberOfPages) }
        } catch (t: Throwable) {
            KvResult.Failure(KvError.ParsingError(message = "PDF illisible : ${t.message}", cause = t))
        }
    }

    actual suspend fun renderPageToPng(path: String, pageIndex: Int): KvResult<ByteArray> =
        withContext(Dispatchers.IO) {
            try {
                Loader.loadPDF(File(path)).use { document ->
                    if (pageIndex !in 0 until document.numberOfPages) {
                        return@withContext KvResult.Failure(
                            KvError.ParsingError(message = "Page PDF hors limites : $pageIndex"),
                        )
                    }
                    val image = PDFRenderer(document).renderImageWithDPI(pageIndex, RENDER_DPI)
                    val output = ByteArrayOutputStream()
                    ImageIO.write(image, "png", output)
                    KvResult.Success(output.toByteArray())
                }
            } catch (t: Throwable) {
                KvResult.Failure(KvError.ParsingError(message = "Rendu de page PDF échoué : ${t.message}", cause = t))
            }
        }
}
