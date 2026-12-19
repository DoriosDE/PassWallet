package org.ligi.passandroid.importer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.ligi.passandroid.model.ArchiveState
import org.ligi.passandroid.model.PassStore
import kotlin.coroutines.CoroutineContext

/**
 * Imports new passes into [passStore]. Whatever the file - Passbook, esPass, a collection, an image or a PDF -
 * afterwards every imported pass is stored, in the active list (also when it was archived before) and
 * auto-grouped with matching active passes (see [org.ligi.passandroid.model.PassGroups.autoGroup]).
 *
 * Updates of a pass do not come through here: they replace a pass and keep its list and pass group.
 *
 * @param fileContext where the files are read and unpacked
 * @param storeContext where the store is changed - the screens use it on the main thread
 */
class PassImport(
    private val passStore: PassStore,
    private val importer: PassImporter,
    private val fileContext: CoroutineContext = Dispatchers.IO,
    private val storeContext: CoroutineContext = Dispatchers.Main,
) {

    /**
     * The imported passes and the problems found on the way - a collection can have both.
     *
     * @param groupedCount how many of the imported passes were auto-grouped
     */
    data class Outcome(val passIds: List<String>, val groupedCount: Int, val errors: List<ImportError>)

    suspend fun import(input: ImportInput): Outcome {
        val result = withContext(fileContext) { importer.import(input.inputStream, input.source) }

        return withContext(storeContext) {
            val passes = result.passIds.mapNotNull { passStore.getPass(it) }
            if (passes.isNotEmpty()) {
                passStore.archive.setState(passes, ArchiveState.ACTIVE)
            }
            Outcome(result.passIds, passStore.groups.autoGroup(result.passIds), result.errors)
        }
    }
}
