package org.ligi.passandroid

import androidx.test.platform.app.InstrumentationRegistry
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.ligi.passandroid.importer.ImageOrPdfImport
import org.ligi.passandroid.importer.PassImporter
import org.ligi.passandroid.model.PassStore
import org.mockito.Mockito.mock

class ThePassImporterOnDevice {

    @Test
    fun testShouldFailForBrokenPass() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val inputStream = instrumentation.context.resources.assets.open("passes/broken/fail.pkpass")

        val importer = PassImporter(context.cacheDir, context.cacheDir, ImageOrPdfImport(context, mock(PassStore::class.java)))
        val outcome = importer.import(inputStream, "none")

        assertThat(outcome.passIds).isEmpty()
        assertThat(outcome.errors).isNotEmpty()
    }
}
