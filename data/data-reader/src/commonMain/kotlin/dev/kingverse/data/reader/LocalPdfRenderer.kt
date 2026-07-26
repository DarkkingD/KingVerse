package dev.kingverse.data.reader

import dev.kingverse.core.common.KvResult

/**
 * Rendu de pages PDF, `expect/actual` par plateforme : Android dispose d'un rendu PDF
 * natif (`android.graphics.pdf.PdfRenderer`) tandis que Desktop n'a aucun équivalent
 * JDK et s'appuie sur Apache PDFBox (voir `LocalPdfRenderer.desktop.kt`).
 *
 * Chaque page est retournée déjà encodée en PNG (`ByteArray`), au même format que les
 * pages CBZ/CBR extraites par [LocalArchiveCodec] — le reste du pipeline (registre,
 * `PageLoader`, décodage en `ImageBitmap` côté `feature-reader`) ne fait aucune
 * distinction entre les trois formats une fois les octets obtenus.
 */
expect object LocalPdfRenderer {
    suspend fun countPages(path: String): KvResult<Int>
    suspend fun renderPageToPng(path: String, pageIndex: Int): KvResult<ByteArray>
}
