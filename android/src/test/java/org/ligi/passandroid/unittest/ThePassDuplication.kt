package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.ligi.passandroid.model.ArchiveState
import org.ligi.passandroid.model.PassGrouping
import org.ligi.passandroid.model.duplicate
import org.ligi.passandroid.model.pass.BarCode
import org.ligi.passandroid.model.pass.PassBarCodeFormat
import org.ligi.passandroid.update.PassUpdater
import java.io.File

class ThePassDuplication {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val directory by lazy { TestPassDirectory(temporaryFolder.newFolder()) }

    private val original = TestPassDirectory.pass("original", "Concert").apply {
        barCode = BarCode(PassBarCodeFormat.QR_CODE, "1234")
        accentColor = 0xFF00897B.toInt()
        serial = "s1"
        passIdent = "pass.example"
        webServiceURL = "https://example.com/passes"
        authToken = "secret"
    }

    private fun duplicateOriginal() = directory.newStore().let { store ->
        store.save(original)
        File(store.directoryOf(original.id), "icon.png").writeText("icon")
        store.archive.setState(original, ArchiveState.ARCHIVED)
        store to store.duplicate(original) { "$it (copy)" }
    }

    @Test
    fun copyHasItsOwnIdAndTheContentOfTheOriginal() {
        val (_, copy) = duplicateOriginal()

        assertThat(copy.id).isNotEqualTo(original.id)
        assertThat(copy.description).isEqualTo("Concert (copy)")
        assertThat(copy.barCode?.message).isEqualTo("1234")
        assertThat(copy.accentColor).isEqualTo(original.accentColor)
    }

    @Test
    fun copyIsStoredWithThePicturesOfTheOriginal() {
        val (store, copy) = duplicateOriginal()

        val reread = directory.newStore().getPass(copy.id)
        assertThat(reread?.id).isEqualTo(copy.id)
        assertThat(reread?.description).isEqualTo("Concert (copy)")
        assertThat(File(store.directoryOf(copy.id), "icon.png").readText()).isEqualTo("icon")
    }

    @Test
    fun copyIsActiveAndGetsNoUpdates() {
        val (store, copy) = duplicateOriginal()

        assertThat(store.archive.stateOf(copy)).isEqualTo(ArchiveState.ACTIVE)
        assertThat(PassUpdater.canUpdate(copy)).isFalse()
    }

    @Test
    fun copyJoinsTheGroupOfTheOriginal() {
        val (_, copy) = duplicateOriginal()

        assertThat(copy.grouping).isEqualTo(original.grouping)
    }

    @Test
    fun copyOfAnUngroupedPassIsInNoGroup() {
        original.grouping = PassGrouping.UngroupedByUser
        val (_, copy) = duplicateOriginal()

        assertThat(copy.grouping).isEqualTo(PassGrouping.None)
    }

    @Test
    fun originalStaysAsItWas() {
        val (store, _) = duplicateOriginal()

        val reread = store.getPass(original.id)
        assertThat(reread?.description).isEqualTo("Concert")
        assertThat(reread?.webServiceURL).isEqualTo("https://example.com/passes")
        assertThat(store.archive.stateOf(original)).isEqualTo(ArchiveState.ARCHIVED)
    }
}
