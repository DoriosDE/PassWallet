package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.ligi.passandroid.model.ArchiveState
import org.ligi.passandroid.model.PassGrouping
import org.ligi.passandroid.model.pass.PassField
import org.ligi.passandroid.model.pass.PassVisualType
import org.ligi.passandroid.update.applyUpdate
import java.io.File

/**
 * The pass store tested through its interface on a real (temporary) directory.
 */
class TheFileSystemPassStore {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val directory by lazy { TestPassDirectory(temporaryFolder.newFolder()) }
    private val settings get() = directory.settings

    private fun newStore() = directory.newStore()

    private fun pass(id: String, description: String) = TestPassDirectory.pass(id, description)

    @Test
    fun savingAPassNotifiesListeners() {
        val store = newStore()

        assertThat(countChanges(store) { store.save(pass("p1", "Concert")) }).isEqualTo(1)
    }

    @Test
    fun changingTheArchiveStateNotifiesListeners() {
        val store = newStore()
        val saved = pass("p1", "Concert")
        store.save(saved)

        assertThat(countChanges(store) { store.archive.setState(saved, ArchiveState.ARCHIVED) }).isEqualTo(1)
    }

    @Test
    fun deletingAPassNotifiesListeners() {
        val store = newStore()
        store.save(pass("p1", "Concert"))

        assertThat(countChanges(store) { store.delete("p1") }).isEqualTo(1)
    }

    /** main.json as written by an older version: a field naming the category in the import language, a stored visual type */
    private fun writeOldMainJson(id: String, typeFieldLabel: String) {
        newStore().save(pass(id, "Concert").apply {
            fields = mutableListOf(
                PassField("seat", "Seat", "12", false, "primaryFields"),
                PassField("", typeFieldLabel, "Cupón", false),
            )
        })
        val mainJson = File(directory.settings.getPassesDir(), "$id/main.json")
        mainJson.writeText(mainJson.readText().replaceFirst("{", """{"visualType":"CREDENTIAL","""))
    }

    private fun mainJsonOf(id: String) = File(directory.settings.getPassesDir(), "$id/main.json")

    @Test
    fun readingAnOldPassDropsTheFieldNamingTheCategoryAndWritesItBackQuietly() {
        listOf("Type", "Typ", "Tipo", "TIPO").forEachIndexed { index, label ->
            writeOldMainJson("old$index", label)
            val store = newStore()

            val notifications = countChanges(store) {
                assertThat(store.getPass("old$index")!!.fields.map { it.key }).describedAs(label).containsExactly("seat")
            }

            assertThat(notifications).isZero()
            assertThat(mainJsonOf("old$index").readText()).doesNotContain("Cupón").doesNotContain("visualType")
        }
    }

    @Test
    fun aFieldTheUserNamedTypeStays() {
        newStore().save(pass("own", "Concert").apply {
            fields = mutableListOf(PassField("type", "Type", "VIP", false), PassField("", "Typ", "VIP", true))
        })

        assertThat(newStore().getPass("own")!!.fields).hasSize(2)
    }

    @Test
    fun theVisualTypeIsNotStoredButWorkedOutFromThePass() {
        writeOldMainJson("p1", "Tipo")

        assertThat(newStore().getPass("p1")!!.visualType).isEqualTo(PassVisualType.DEFAULT)

        newStore().save(pass("p2", "Concert"))
        assertThat(mainJsonOf("p2").readText()).doesNotContain("visualType")
    }

    @Test
    fun readingAPassThatIsUpToDateWritesNothing() {
        newStore().save(pass("p1", "Concert"))
        mainJsonOf("p1").setLastModified(1_000_000L)

        newStore().getPass("p1")

        assertThat(mainJsonOf("p1").lastModified()).isEqualTo(1_000_000L)
    }

    @Test
    fun savedPassSurvivesRestartWithGroupAndArchiveState() {
        val store = newStore()
        val saved = pass("p1", "Concert")
        store.save(saved)
        store.archive.setState(saved, ArchiveState.ARCHIVED)

        val restarted = newStore()
        val loaded = restarted.getPass("p1")

        assertThat(loaded).isNotNull
        assertThat(loaded!!.description).isEqualTo("Concert")
        assertThat(loaded.grouping).isEqualTo(PassGrouping.InGroup("group"))
        assertThat(restarted.archive.isArchived(loaded)).isTrue()
    }

    @Test
    fun deletedPassIsGoneFromStoreAndLists() {
        val store = newStore()
        val kept = pass("kept", "Kept")
        val deleted = pass("deleted", "Deleted")
        store.save(kept)
        store.save(deleted)
        store.archive.setState(kept, ArchiveState.ARCHIVED)
        store.archive.setState(deleted, ArchiveState.ARCHIVED)

        assertThat(store.delete("deleted")).isTrue()

        assertThat(store.getPass("deleted")).isNull()
        assertThat(store.archive.passesIn(ArchiveState.ARCHIVED).map { it.id }).containsExactly("kept")
        val restarted = newStore()
        assertThat(restarted.getPass("deleted")).isNull()
        assertThat(restarted.archive.passesIn(ArchiveState.ARCHIVED).map { it.id }).containsExactly("kept")
    }

    @Test
    fun reloadReadsPassAgainAfterItsFilesWereReplaced() {
        val store = newStore()
        store.save(pass("p1", "Old version"))
        assertThat(store.getPass("p1")!!.description).isEqualTo("Old version")

        // files replaced behind the store's back - as a pass update does
        newStore().save(pass("p1", "New version"))

        assertThat(store.reload("p1")!!.description).isEqualTo("New version")
        assertThat(store.getPass("p1")!!.description).isEqualTo("New version")
    }

    @Test
    fun reloadOfRemovedPassReturnsNull() {
        val store = newStore()
        store.save(pass("p1", "Concert"))
        File(settings.getPassesDir(), "p1").deleteRecursively()

        assertThat(store.reload("p1")).isNull()
        assertThat(store.getPass("p1")).isNull()
    }

    @Test
    fun reloadAllMergesRestoredPassesAndArchiveStateWithDevicePasses() {
        val store = newStore()
        val deviceOnly = pass("device-only", "Device only")
        val both = pass("both", "Device version")
        store.save(deviceOnly)
        store.save(both)
        store.archive.setState(deviceOnly, ArchiveState.ARCHIVED)
        store.archive.setState(both, ArchiveState.ACTIVE)

        // a backup import copies its passes and its archive state over the existing files
        File(settings.getPassesDir(), "both").deleteRecursively()
        val backup = newStore()
        backup.save(pass("both", "Backup version"))
        backup.save(pass("restored", "Restored"))
        File(settings.getStateDir(), "archive_state.json")
            .writeText("""{"both":"${ArchiveState.ARCHIVED.storedValue}","restored":"${ArchiveState.ARCHIVED.storedValue}"}""")

        store.reloadAll()

        assertThat(store.getPass("both")!!.description).isEqualTo("Backup version")
        assertThat(store.archive.passesIn(ArchiveState.ARCHIVED).map { it.id })
            .containsOnly("device-only", "both", "restored")
        assertThat(store.archive.passesIn(ArchiveState.ACTIVE)).isEmpty()
    }

    @Test
    fun reloadAllWithBrokenArchiveStateKeepsCurrentState() {
        val store = newStore()
        val archived = pass("archived", "Archived")
        store.save(archived)
        store.archive.setState(archived, ArchiveState.ARCHIVED)
        File(settings.getStateDir(), "archive_state.json").writeText("[1, 2, 3]")

        store.reloadAll()

        assertThat(store.archive.passesIn(ArchiveState.ARCHIVED).map { it.id }).containsExactly("archived")
    }

    @Test
    fun readsTheStoredArchiveState() {
        val store = newStore()
        store.save(pass("archived", "Archived"))
        store.save(pass("active", "Active"))
        settings.getStateDir().mkdirs()
        File(settings.getStateDir(), "archive_state.json").writeText("""{"archived":"archived","active":"active"}""")

        val restarted = newStore()
        restarted.syncArchiveWithStorage()

        assertThat(restarted.archive.passesIn(ArchiveState.ARCHIVED).map { it.id }).containsExactly("archived")
        assertThat(restarted.archive.passesIn(ArchiveState.ACTIVE).map { it.id }).containsExactly("active")
    }

    @Test
    fun ungroupedByUserAndNoGroupSurviveRestart() {
        val store = newStore()
        store.save(pass("ungrouped", "Ungrouped").apply { grouping = PassGrouping.UngroupedByUser })
        store.save(pass("single", "Single").apply { grouping = PassGrouping.None })

        val restarted = newStore()

        assertThat(restarted.getPass("ungrouped")!!.grouping).isEqualTo(PassGrouping.UngroupedByUser)
        assertThat(restarted.getPass("single")!!.grouping).isEqualTo(PassGrouping.None)
    }

    @Test
    fun applyingAnUpdateWithANewIdReplacesTheOldPassAndKeepsItsGroup() {
        val store = newStore()
        val old = pass("old-id", "Old").apply { grouping = PassGrouping.InGroup("stack") }
        store.save(old)
        store.archive.setState(old, ArchiveState.ARCHIVED)
        // the update was imported under a new id
        newStore().save(pass("new-id", "New").apply { grouping = PassGrouping.None })

        val updated = store.applyUpdate(previous = old, updatedPassId = "new-id")

        assertThat(updated!!.description).isEqualTo("New")
        assertThat(updated.grouping).isEqualTo(PassGrouping.InGroup("stack"))
        assertThat(store.getPass("old-id")).isNull()
        assertThat(newStore().getPass("new-id")!!.grouping).isEqualTo(PassGrouping.InGroup("stack"))
    }
}
