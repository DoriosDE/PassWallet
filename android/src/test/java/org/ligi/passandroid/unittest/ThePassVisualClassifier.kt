package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.ligi.passandroid.model.pass.PassField
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.model.pass.PassType
import org.ligi.passandroid.model.pass.PassVisualClassifier
import org.ligi.passandroid.model.pass.PassVisualType
import org.ligi.passandroid.ui.rendering.PassRenderers

class ThePassVisualClassifier {

    @Test
    fun detectsColegioCredentialEvenWhenPassKitTypeIsEvent() {
        val pass = Pass("credential").apply {
            type = PassType.EVENT
            description = "Carnet colegial digital"
            passIdent = "pass.com.adasistemas.carnetcolegial"
            fields = mutableListOf(
                PassField("colegiado", null, "0004055", false, "headerFields"),
                PassField("nombre", "NOMBRE", "JAIME RUIZ FRONTERA", false, "secondaryFields"),
                PassField("nif", "D.N.I/N.I.F", "25191643L", false, "auxiliaryFields")
            )
        }

        assertThat(PassVisualClassifier.classify(pass)).isEqualTo(PassVisualType.CREDENTIAL)
    }

    @Test
    fun credentialRendererUsesHolderNameAndCredentialNumber() {
        val pass = Pass("credential").apply {
            description = "Carnet colegial digital"
            fields = mutableListOf(
                PassField("colegiado", null, "0004055", false, "headerFields"),
                PassField("nombre", "NOMBRE", "JAIME RUIZ FRONTERA", false, "secondaryFields"),
                PassField("nif", "D.N.I/N.I.F", "25191643L", false, "auxiliaryFields")
            )
        }

        val renderer = PassRenderers.forPass(pass)

        assertThat(renderer.listTitle(pass)).isEqualTo("JAIME RUIZ FRONTERA")
        assertThat(renderer.listMeta(pass)).isEqualTo("Colegiado: 0004055")
    }

    @Test
    fun doesNotTreatBoardingPassAsCredential() {
        val pass = Pass("boarding").apply {
            type = PassType.PKBOARDING
            description = "Membership boarding pass"
            fields = mutableListOf(PassField("member", "Member", "42", false, "headerFields"))
        }

        assertThat(PassVisualClassifier.classify(pass)).isEqualTo(PassVisualType.DEFAULT)
    }

    private fun renfeCard() = Pass("renfe").apply {
        type = PassType.GENERIC
        creator = "RENFE OPERADORA"
        description = "Tarjeta Renfe"
        fields = mutableListOf(PassField("numTarjeta", "Nº tarjeta", "6012 3456", false))
    }

    @Test
    fun detectsLegacyStoreCards() {
        assertThat(PassVisualClassifier.classify(renfeCard())).isEqualTo(PassVisualType.LEGACY_STORE_CARD)
        listOf("numtarjeta", "Nº MAS", "Tarjeta Plata").forEach { marker ->
            val pass = Pass(marker).apply { fields = mutableListOf(PassField("card", marker, "1", false)) }
            assertThat(PassVisualClassifier.classify(pass)).describedAs(marker).isEqualTo(PassVisualType.LEGACY_STORE_CARD)
        }
    }

    @Test
    fun aCredentialIsNeverALegacyStoreCard() {
        val pass = renfeCard().apply {
            description = "Carnet Renfe"
            fields.add(PassField("nif", "D.N.I/N.I.F", "25191643L", false, "auxiliaryFields"))
        }

        assertThat(PassVisualClassifier.classify(pass)).isEqualTo(PassVisualType.CREDENTIAL)
    }

    @Test
    fun theVisualTypeFollowsEditedFieldsRightAway() {
        val pass = Pass("edited").apply { description = "Membership card" }
        assertThat(pass.visualType).isEqualTo(PassVisualType.DEFAULT)

        pass.fields.add(PassField("member", "Member number", "42", false))

        assertThat(pass.visualType).isEqualTo(PassVisualType.CREDENTIAL)
    }
}
