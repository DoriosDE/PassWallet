package org.ligi.passandroid.importer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.ParcelFileDescriptor
import okio.buffer
import okio.source
import org.ligi.passandroid.templates.createPassForImageImport
import org.ligi.passandroid.templates.createPassForPDFImport
import org.ligi.passandroid.model.ArchiveState
import org.ligi.passandroid.model.PassStore
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.pdf.PDF_MAGIC
import org.ligi.passandroid.pdf.firstPdfPageResult
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

/**
 * Turns an image or the first page of a PDF into a simple pass that shows it (Android adapter of [FallbackImport]).
 */
class ImageOrPdfImport(private val context: Context, private val passStore: PassStore) : FallbackImport {

    override fun import(file: File): String? = importImage(file) ?: importPdf(file)

    private fun importImage(file: File): String? {
        BitmapFactory.decodeFile(file.absolutePath) ?: return null

        return storePassShowing(createPassForImageImport(context.resources)) { strip -> file.copyTo(strip) }
    }

    private fun importPdf(file: File): String? = try {
        if (file.source().buffer().use { it.readUtf8(4) } != PDF_MAGIC) {
            null
        } else {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                descriptor.firstPdfPageResult(context.resources.displayMetrics.widthPixels, maxPages = 1) { pdfBitmap ->
                    storePassShowing(createPassForPDFImport(context.resources)) { strip ->
                        FileOutputStream(strip).use { pdfBitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    }
                }
            }
        }
    } catch (e: Exception) {
        Timber.w(e, "could not inspect PDF import")
        null
    }

    /** stores [pass] as active pass; [writeStrip] writes the picture it shows (strip.png) */
    private fun storePassShowing(pass: Pass, writeStrip: (File) -> Unit): String {
        val passDir = passStore.directoryOf(pass.id)
        passDir.mkdirs()
        writeStrip(File(passDir, "strip.png"))

        passStore.save(pass)
        passStore.archive.setState(pass, ArchiveState.ACTIVE)
        return pass.id
    }
}
