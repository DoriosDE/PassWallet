package org.ligi.passandroid.unittest

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.assertj.core.api.Assertions.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.ligi.passandroid.importer.FallbackImport
import org.ligi.passandroid.importer.ImportInput
import org.ligi.passandroid.importer.PassImport
import org.ligi.passandroid.importer.PassImporter
import org.ligi.passandroid.model.ArchiveState
import org.ligi.passandroid.model.FileSystemPassStore
import org.ligi.passandroid.model.PassGrouping
import org.ligi.passandroid.model.pass.Pass
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Importing new passes ([PassImport]) into a real store on a temporary directory: whatever the file,
 * every imported pass ends up stored, active and auto-grouped.
 */
class ThePassImport {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val directory by lazy { TestPassDirectory(temporaryFolder.newFolder()) }
    private val store: FileSystemPassStore by lazy { directory.newStore() }
    private val workDir by lazy { temporaryFolder.newFolder("work") }

    /** stands in for the image / PDF import: stores a simple pass, like ImageOrPdfImport */
    private val imageImport = FallbackImport { _ ->
        Pass("image-pass").also { store.save(it) }.id
    }

    private val passImport by lazy {
        PassImport(store, PassImporter(store.directory, workDir, imageImport), fileContext = Dispatchers.Unconfined, storeContext = Dispatchers.Unconfined)
    }

    private fun import(bytes: ByteArray) = runBlocking { passImport.import(ImportInput("test", ByteArrayInputStream(bytes))) }

    private fun zipOf(vararg entries: Pair<String, String>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    private fun concertTicket(id: String) = zipOf(
        "manifest.json" to """{"pass.json":"$id"}""",
        "pass.json" to """
            {
              "description": "Concert ticket",
              "passTypeIdentifier": "pass.com.tickets",
              "relevantDate": "2026-12-05T20:00+01:00",
              "eventTicket": {"primaryFields": [{"key": "seat", "label": "Seat", "value": "$id"}]}
            }
        """.trimIndent(),
    )

    private fun activeIds() = store.archive.passesIn(ArchiveState.ACTIVE).map { it.id }

    @Test
    fun anImportedPkpassIsStoredAndActive() {
        val outcome = import(concertTicket("ticket-1"))

        assertThat(outcome.passIds).containsExactly("ticket-1")
        assertThat(outcome.errors).isEmpty()
        assertThat(activeIds()).containsExactly("ticket-1")
        assertThat(directory.newStore().getPass("ticket-1")!!.description).isEqualTo("Concert ticket")
    }

    @Test
    fun anImportedImageIsActiveLikeAnyOtherPass() {
        val outcome = import("not a pass archive".toByteArray())

        assertThat(outcome.passIds).containsExactly("image-pass")
        assertThat(activeIds()).containsExactly("image-pass")
    }

    @Test
    fun aPassImportedAgainComesBackFromTheArchive() {
        import(concertTicket("ticket-1"))
        store.archive.setState(store.getPass("ticket-1")!!, ArchiveState.ARCHIVED)

        import(concertTicket("ticket-1"))

        assertThat(activeIds()).containsExactly("ticket-1")
    }

    @Test
    fun aMatchingTicketIsAutoGroupedWithTheActivePassesAndCounted() {
        import(concertTicket("ticket-1"))

        val outcome = import(concertTicket("ticket-2"))

        assertThat(outcome.groupedCount).isEqualTo(1)
        val grouping = directory.newStore().getPass("ticket-2")!!.grouping
        assertThat(grouping).isInstanceOf(PassGrouping.InGroup::class.java)
        assertThat(directory.newStore().getPass("ticket-1")!!.grouping).isEqualTo(grouping)
    }

    @Test
    fun withGroupingOffNothingIsGrouped() {
        directory.groupingEnabled = false
        import(concertTicket("ticket-1"))

        assertThat(import(concertTicket("ticket-2")).groupedCount).isZero()
    }

    @Test
    fun aBrokenFileImportsNothingAndAnnouncesNothing() {
        var outcome: PassImport.Outcome? = null
        val changes = countChanges(store) { outcome = import(zipOf("readme.txt" to "no pass")) }

        assertThat(outcome!!.passIds).isEmpty()
        assertThat(outcome!!.errors).isNotEmpty()
        assertThat(changes).isZero()
        assertThat(activeIds()).isEmpty()
    }
}
