package org.ligi.passandroid.model.pass

/**
 * Works out how a pass is shown from its content (see [Pass.visualType]). A credential is never a legacy store card.
 */
object PassVisualClassifier {

    fun classify(pass: Pass): PassVisualType = when {
        looksLikeCredential(pass) -> PassVisualType.CREDENTIAL
        looksLikeLegacyStoreCard(pass) -> PassVisualType.LEGACY_STORE_CARD
        else -> PassVisualType.DEFAULT
    }

    private fun looksLikeLegacyStoreCard(pass: Pass): Boolean {
        val text = buildString {
            append(pass.description.orEmpty()).append(' ')
            append(pass.creator.orEmpty()).append(' ')
            pass.fields.forEach { field ->
                append(field.key.orEmpty()).append(' ')
                append(field.label.orEmpty()).append(' ')
                append(field.value.orEmpty()).append(' ')
            }
        }.lowercase()
        return LEGACY_STORE_CARD_MARKERS.any { text.contains(it) }
    }

    private val LEGACY_STORE_CARD_MARKERS = listOf("renfe", "numtarjeta", "nº mas", "tarjeta plata")

    private fun looksLikeCredential(pass: Pass): Boolean {
        if (pass.type == PassType.BOARDING || pass.type == PassType.PKBOARDING) return false

        val metadataText = listOfNotNull(pass.passIdent, pass.description, pass.creator)
            .joinToString(" ")
            .normalizedForClassification()

        val fieldText = pass.fields
            .joinToString(" ") { listOfNotNull(it.key, it.label, it.value).joinToString(" ") }
            .normalizedForClassification()

        val explicitCredentialMetadata = listOf(
            "carnet",
            "credential",
            "identity",
            "identificacion",
            "identification",
            "colegial",
            "membership",
            "member card"
        ).any { metadataText.contains(it) }

        val hasCredentialIdentifier = listOf(
            "colegiado",
            "colegiada",
            "nif",
            "dni",
            "d.n.i",
            "member number",
            "membership number",
            "license number",
            "licence number"
        ).any { fieldText.contains(it) }

        val hasHolderName = pass.fields.any { field ->
            listOfNotNull(field.key, field.label)
                .joinToString(" ")
                .normalizedForClassification()
                .let { it == "nombre" || it == "name" || it.contains("holder") || it.contains("titular") }
        }

        return explicitCredentialMetadata && (hasCredentialIdentifier || hasHolderName)
    }

    private fun String.normalizedForClassification(): String {
        return lowercase()
            .replace('á', 'a')
            .replace('é', 'e')
            .replace('í', 'i')
            .replace('ó', 'o')
            .replace('ú', 'u')
            .replace('ü', 'u')
            .replace('ñ', 'n')
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
