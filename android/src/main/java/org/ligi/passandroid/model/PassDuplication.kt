package org.ligi.passandroid.model

import org.ligi.passandroid.json.PassWalletMoshi
import org.ligi.passandroid.model.pass.Pass
import java.util.UUID

private val passAdapter by lazy { PassWalletMoshi.create().adapter(Pass::class.java) }

/**
 * Stores a copy of [pass] as a new active pass with its own id, with all its pictures and files, and returns it.
 * The copy joins the group of the original, if it is in one. It gets no updates from the provider
 * (an update would overwrite the changes made to the copy). [copyDescription] makes the copy's title from
 * the original's.
 */
fun PassStore.duplicate(pass: Pass, copyDescription: (String) -> String): Pass {
    val copyId = UUID.randomUUID().toString()

    @Suppress("UNCHECKED_CAST")
    val json = (passAdapter.toJsonValue(pass) as Map<String, Any?>) + ("id" to copyId)
    val copy = checkNotNull(passAdapter.fromJsonValue(json)).apply {
        description = copyDescription(pass.description.orEmpty())
        grouping = pass.grouping.group ?: PassGrouping.None
        authToken = null
        webServiceURL = null
    }

    directoryOf(pass.id).copyRecursively(directoryOf(copyId))
    save(copy)
    archive.setState(copy, ArchiveState.ACTIVE)
    return copy
}
