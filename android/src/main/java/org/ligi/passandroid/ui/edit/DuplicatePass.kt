package org.ligi.passandroid.ui.edit

import android.app.Activity
import android.content.Intent
import org.ligi.passandroid.R
import org.ligi.passandroid.model.PassGroups
import org.ligi.passandroid.model.PassStore
import org.ligi.passandroid.model.duplicate
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.ui.EXTRA_PASS_ID
import org.ligi.passandroid.ui.showConfirmationDialog

/**
 * Stores a copy of [pass] (see [duplicate]) and opens it in the editor, to adapt it right away.
 * When the original is in no group, asks first whether original and copy should be grouped - not for an archived
 * original, as the copy is active and a group belongs to one list.
 */
fun Activity.duplicatePassAndEdit(passStore: PassStore, pass: Pass) {
    val copy = passStore.duplicate(pass) { title ->
        if (title.isBlank()) getString(R.string.pass_copy) else getString(R.string.pass_copy_title, title)
    }
    val openEditor = { startActivity(Intent(this, PassEditActivity::class.java).putExtra(EXTRA_PASS_ID, copy.id)) }

    if (copy.grouping.group != null || passStore.archive.isArchived(pass)) {
        openEditor()
        return
    }

    showConfirmationDialog(
        titleRes = R.string.pass_copy_group_title,
        message = getString(R.string.pass_copy_group_message),
        confirmTextRes = R.string.pass_copy_group_confirm,
        cancelTextRes = R.string.pass_copy_group_decline,
        iconRes = R.drawable.ic_pass_group_24,
        onCancel = openEditor,
    ) {
        PassGroups.join(copy, pass).forEach { passStore.save(it) }
        openEditor()
    }
}
