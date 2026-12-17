package org.ligi.passandroid.ui.scan

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import okio.buffer
import okio.source
import org.ligi.passandroid.pdf.PDF_MAGIC
import org.ligi.passandroid.pdf.firstPdfPageResult

private const val MAX_PICKED_IMAGE_SIZE = 1800

/** width PDF pages are rendered at to look for a barcode - about 240 dpi for A4, enough for small barcodes */
private const val PDF_PAGE_WIDTH = 2000

/** pages of a picked PDF that are searched for a barcode */
private const val MAX_PDF_PAGES = 10

/** true when the file at [uri] is a PDF (judged by its first bytes, as the file name or type may be missing) */
fun ContentResolver.isPdf(uri: Uri): Boolean =
    openInputStream(uri)?.source()?.buffer()?.use { it.request(PDF_MAGIC.length.toLong()) && it.readUtf8(PDF_MAGIC.length.toLong()) == PDF_MAGIC }
        ?: false

/** the first barcode [decoder] finds on the first [MAX_PDF_PAGES] pages of the PDF at [uri], or null */
fun ContentResolver.findBarcodeInPdf(uri: Uri, decoder: BarcodeDecoder): ScannedBarcode? =
    openFileDescriptor(uri, "r")?.use { descriptor ->
        descriptor.firstPdfPageResult(PDF_PAGE_WIDTH, MAX_PDF_PAGES) { page -> decoder.decode(page, tryTurned = false) }
    }

/**
 * Reads the picture at [uri], scaled down by powers of two until neither side is longer than
 * [MAX_PICKED_IMAGE_SIZE] - big enough to find a barcode, small enough for memory. Null when it cannot be read.
 */
fun ContentResolver.loadPickedImage(uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

    var sampleSize = 1
    while ((bounds.outWidth / sampleSize) > MAX_PICKED_IMAGE_SIZE || (bounds.outHeight / sampleSize) > MAX_PICKED_IMAGE_SIZE) {
        sampleSize *= 2
    }

    return openInputStream(uri)?.use {
        BitmapFactory.decodeStream(
            it,
            null,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        )
    }
}
