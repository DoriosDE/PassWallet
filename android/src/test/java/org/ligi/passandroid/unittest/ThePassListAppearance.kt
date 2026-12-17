package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.model.pass.PassField
import org.ligi.passandroid.templates.APP
import org.ligi.passandroid.ui.rendering.PassListAppearance
import org.threeten.bp.ZoneOffset
import org.threeten.bp.ZonedDateTime

class ThePassListAppearance {

    private fun ownPass(title: String) = Pass("own").apply {
        app = APP
        description = title
        fields = mutableListOf(PassField(null, "Kinder", "2/10", false))
    }

    private val date = ZonedDateTime.of(2027, 8, 7, 10, 0, 0, 0, ZoneOffset.UTC)

    @Test
    fun ownPassShowsItsTitle() {
        val appearance = PassListAppearance(ownPass("Balorig 30"))

        assertThat(appearance.headerLabel).isNull()
        assertThat(appearance.headerValue).isEqualTo("Balorig 30")
    }

    @Test
    fun ownPassWithDateShowsTitleAboveDate() {
        val pass = ownPass("Balorig 30").apply { calendarTimespan = Pass.TimeSpan(from = date) }
        val appearance = PassListAppearance(pass)

        assertThat(appearance.headerLabel).isEqualTo("Balorig 30")
        assertThat(appearance.headerValue).contains("2027")
    }

    @Test
    fun headerFieldWinsOverTheTitle() {
        val pass = ownPass("Balorig 30").apply {
            fields.add(PassField("level", "Autostadt Key", "Classic", false, "headerFields"))
        }
        val appearance = PassListAppearance(pass)

        assertThat(appearance.headerLabel).isEqualTo("Autostadt Key")
        assertThat(appearance.headerValue).isEqualTo("Classic")
    }

    @Test
    fun importedPassDoesNotShowItsDescription() {
        val pass = Pass("imported").apply { description = "Boarding pass for flight LH 123" }
        val appearance = PassListAppearance(pass)

        assertThat(appearance.headerLabel).isNull()
        assertThat(appearance.headerValue).isNull()
    }
}
