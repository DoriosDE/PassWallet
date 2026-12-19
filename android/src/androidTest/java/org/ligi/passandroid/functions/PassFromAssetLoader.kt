package org.ligi.passandroid.functions

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Fail.fail
import org.ligi.passandroid.importer.ImportInput
import org.ligi.passandroid.model.PassStore
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.reader.PkpassReader
import org.ligi.passandroid.importer.ImageOrPdfImport
import org.ligi.passandroid.importer.PassImporter
import org.mockito.Mockito.mock
import java.io.File


private fun getTestTargetPath(context: Context) = File(context.cacheDir, "test_passes")


fun loadPassFromAsset(asset: String, callback: (pass: Pass?) -> Unit) {
    try {

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val inputStream = instrumentation.context.resources.assets.open(asset)
        val importInput = ImportInput("none", inputStream)

        val targetPath = getTestTargetPath(instrumentation.targetContext)
        val targetContext = instrumentation.targetContext
        val importer = PassImporter(targetPath, targetContext.cacheDir, ImageOrPdfImport(targetContext, mock(PassStore::class.java)))
        val outcome = importer.import(importInput.inputStream, importInput.source, overwrite = true)

        assertThat(outcome.errors).isEmpty()
        val uuid = outcome.passIds.first()
        callback.invoke(PkpassReader.read(File(targetPath, uuid), "en"))

    } catch (e: Exception) {
        fail("should be able to load file ", e)
    }

}
