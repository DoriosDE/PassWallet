package org.ligi.passandroid.unittest

import android.content.Context
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.ligi.passandroid.json.PassWalletMoshi
import org.ligi.passandroid.model.FileSystemPassStore
import org.ligi.passandroid.model.PassGrouping
import org.ligi.passandroid.model.PassStore
import org.ligi.passandroid.model.Settings
import org.ligi.passandroid.model.PassSortOrder
import org.ligi.passandroid.model.pass.Pass
import org.mockito.Mockito.mock
import java.io.File
import org.ligi.passandroid.reader.PkpassReader

/**
 * App storage (passes + state) in a test directory, with real pass stores working on it.
 */
class TestPassDirectory(root: File) {

    var sortOrder = PassSortOrder.DATE_DESC
    var groupingEnabled = true

    val settings = object : Settings {
        override fun getSortOrder() = sortOrder
        override fun doTraceDroidEmailSend() = false
        override fun getPassesDir() = File(root, "passes")
        override fun getStateDir() = File(root, "state")
        override fun isAutomaticLightEnabled() = false
        override fun isGroupingEnabled() = groupingEnabled
    }

    private val moshi = PassWalletMoshi.create()

    /** a fresh store on this directory - like the app after a restart */
    fun newStore() = FileSystemPassStore(settings, moshi) { passDirectory -> PkpassReader.read(passDirectory, "en", mock(Context::class.java)) }

    companion object {
        fun pass(id: String, description: String) = Pass(id).apply {
            this.description = description
            grouping = PassGrouping.InGroup("group")
        }
    }
}

/**
 * How many changes [store] announces while [action] runs. The collector runs unconfined, so it sees every
 * announcement right away and none are merged.
 */
fun countChanges(store: PassStore, action: () -> Unit): Int = runBlocking {
    var count = 0
    val collector = launch(Dispatchers.Unconfined, start = CoroutineStart.UNDISPATCHED) { store.changes.collect { count++ } }
    action()
    collector.cancel()
    count
}
