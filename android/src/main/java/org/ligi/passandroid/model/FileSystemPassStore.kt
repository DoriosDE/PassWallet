package org.ligi.passandroid.model

import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okio.buffer
import okio.sink
import okio.source
import org.ligi.passandroid.BuildConfig
import org.ligi.passandroid.model.pass.Pass
import java.io.File

/**
 * Stores every pass in its own directory below [Settings.getPassesDir] (main.json plus images / the original pass files).
 *
 * @param readPkpass reads a pass directory that only holds an extracted pkpass (no main.json yet) - see PkpassReader
 */
class FileSystemPassStore(
        private val settings: Settings,
        private val moshi: Moshi,
        private val readPkpass: (passDirectory: File) -> Pass?,
) : PassStore {

    private val mutableChanges = MutableSharedFlow<PassStoreChange>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val changes = mutableChanges.asSharedFlow()

    override val directory: File = settings.getPassesDir()

    /** passes read so far - files are only read once, see [reload] / [reloadAll] after changes on disk */
    private val passMap = HashMap<String, Pass>()

    override val archive: PassArchive by lazy {
        val archiveStateFile = File(settings.getStateDir(), ARCHIVE_STATE_FILE)
        FileBackedPassArchive(archiveStateFile, this, moshi, ::notifyChange)
    }

    override val groups: PassGroups by lazy {
        PassGroups(this, settings) { passes ->
            if (passes.isNotEmpty()) {
                passes.forEach(::write)
                notifyChange()
            }
        }
    }

    override fun save(pass: Pass) {
        write(pass)
        notifyChange()
    }

    /** writes main.json of the pass - without announcing it, e.g. when a pass is only brought up to date while read */
    private fun write(pass: Pass) {
        val jsonAdapter = moshi.adapter(Pass::class.java)

        val passDirectory = directoryOf(pass.id)

        if (!passDirectory.exists()) {
            passDirectory.mkdirs()
        }

        val buffer = File(passDirectory, "main.json").sink().buffer()

        if (BuildConfig.DEBUG) {
            val of = com.squareup.moshi.JsonWriter.of(buffer)
            of.indent = "  "
            jsonAdapter.toJson(of, pass)
            buffer.close()
            of.close()
        } else {
            jsonAdapter.toJson(buffer, pass)
            buffer.close()
        }

        passMap[pass.id] = pass
    }

    private fun readPass(id: String): Pass? {
        val passDirectory = directoryOf(id)

        if (!passDirectory.exists() || !passDirectory.isDirectory) {
            return null
        }

        val file = File(passDirectory, "main.json")
        var result: Pass? = null
        var dirty = true
        if (file.exists()) {
            val jsonAdapter = moshi.adapter(Pass::class.java)
            dirty = false
            try {
                result = jsonAdapter.fromJson(file.source().buffer())
            } catch (ignored: JsonDataException) {
            }
        }

        if (result == null && File(passDirectory, "pass.json").exists()) {
            result = readPkpass(passDirectory)
        }

        if (result != null) {
            if (dropFieldNamingTheCategory(result)) {
                dirty = true
            }
            if (dirty) {
                write(result)
            }
            passMap[id] = result
        }

        return result
    }

    /**
     * Older versions added a front field naming the category, in the language of the import - the pass page now shows
     * the category itself. Returns true when the field was found and removed.
     */
    private fun dropFieldNamingTheCategory(pass: Pass): Boolean = pass.fields.removeAll { field ->
        field.key.isNullOrEmpty() && !field.hide && field.label?.lowercase() in CATEGORY_FIELD_LABELS
    }

    override fun getPass(id: String): Pass? {
        return passMap[id] ?: readPass(id)
    }

    override fun reload(id: String): Pass? {
        passMap.remove(id)
        return readPass(id)
    }

    override fun reloadAll() {
        passMap.clear()
        archive.mergeFromStorage()
        syncArchiveWithStorage()
        notifyChange()
    }

    override fun delete(id: String): Boolean {
        val result = directoryOf(id).deleteRecursively()
        if (result) {
            passMap.remove(id)
            // also announces the change
            archive.removePass(id)
        }
        return result
    }

    override fun directoryOf(id: String): File {
        return File(directory, id)
    }

    private fun notifyChange() {
        mutableChanges.tryEmit(PassStoreChange)
    }

    override fun syncArchiveWithStorage() {
        val existingPassIds = directory.listFiles()?.map { it.name }?.filter { getPass(it) != null }.orEmpty()
        archive.syncWith(existingPassIds)
    }

    companion object {
        /** archive state of all passes, below [Settings.getStateDir] - also part of backups */
        const val ARCHIVE_STATE_FILE = "archive_state.json"

        /** the label of the field naming the category, in every language it was written in (string "type") */
        private val CATEGORY_FIELD_LABELS = setOf("type", "typ", "tipo")
    }
}
