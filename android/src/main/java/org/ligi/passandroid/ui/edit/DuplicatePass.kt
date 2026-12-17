package org.ligi.passandroid.ui.edit

import android.content.Context
import android.content.Intent
import org.ligi.passandroid.R
import org.ligi.passandroid.model.PassStore
import org.ligi.passandroid.model.duplicate
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.ui.EXTRA_PASS_ID

/** stores a copy of [pass] (see [duplicate]) and opens it in the editor, to adapt it right away */
fun Context.duplicatePassAndEdit(passStore: PassStore, pass: Pass) {
    val copy = passStore.duplicate(pass) { title ->
        if (title.isBlank()) getString(R.string.pass_copy) else getString(R.string.pass_copy_title, title)
    }
    startActivity(Intent(this, PassEditActivity::class.java).putExtra(EXTRA_PASS_ID, copy.id))
}
