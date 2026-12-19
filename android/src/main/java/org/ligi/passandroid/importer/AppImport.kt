package org.ligi.passandroid.importer

import android.content.Context
import org.ligi.passandroid.model.PassStore

/** the importer of the app: passes go into [passStore], images and PDFs become simple passes */
fun Context.passImporter(passStore: PassStore) = PassImporter(
    passesDir = passStore.directory,
    workDir = cacheDir,
    fallbackImport = ImageOrPdfImport(this, passStore),
)

/** importing new passes in the app - see [PassImport] */
fun Context.passImport(passStore: PassStore) = PassImport(passStore, passImporter(passStore))

/** all problems of an import as one translated text for an error dialog - empty without problems */
fun Context.importErrorText(errors: List<ImportError>): String = errors.joinToString("\n\n") { error ->
    if (error.detail != null) getString(error.messageRes, error.detail) else getString(error.messageRes)
}
