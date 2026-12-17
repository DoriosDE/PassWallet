package org.ligi.passandroid.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

/** the first bytes of every PDF file */
const val PDF_MAGIC = "%PDF"

/**
 * Renders the pages of the PDF in [descriptor] one by one, each [widthPixels] wide, on white ground
 * (a PDF page itself is transparent where nothing is drawn).
 * [onPage] gets each page's picture and returns a result to stop, or null to go on with the next page.
 * The picture is recycled after [onPage]. At most [maxPages] pages are rendered.
 * Returns the first non-null result of [onPage], or null.
 */
fun <T : Any> ParcelFileDescriptor.firstPdfPageResult(
    widthPixels: Int,
    maxPages: Int = Int.MAX_VALUE,
    onPage: (Bitmap) -> T?,
): T? = PdfRenderer(this).use { renderer ->
    (0 until minOf(renderer.pageCount, maxPages)).firstNotNullOfOrNull { index ->
        val bitmap = renderer.openPage(index).use { page ->
            val height = (widthPixels * page.height.toFloat() / page.width).roundToInt().coerceAtLeast(1)
            createBitmap(widthPixels, height).also {
                it.eraseColor(Color.WHITE)
                page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        }
        try {
            onPage(bitmap)
        } finally {
            bitmap.recycle()
        }
    }
}
