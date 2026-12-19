package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.ui.rendering.PassColors

class ThePassColors {

    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()

    private fun pass(background: Long, foreground: String? = null, label: String? = null) = Pass("p").apply {
        accentColor = background.toInt()
        foregroundColorValue = foreground
        labelColorValue = label
    }

    private fun colors(background: Long, foreground: String? = null, label: String? = null) =
        PassColors(pass(background, foreground, label))

    /** [color] with alpha 210 - labels are a bit lighter than values */
    private fun asLabel(color: Int) = (color and 0x00FFFFFF) or (210 shl 24)

    @Test
    fun theBackgroundIsTheAccentColorOfThePass() {
        assertThat(colors(0xFF336699).background).isEqualTo(0xFF336699.toInt())
    }

    @Test
    fun withoutOwnColorsTextIsBlackOnLightAndWhiteOnDarkBackgrounds() {
        assertThat(colors(0xFFFFFFFF).foreground).isEqualTo(black)
        assertThat(colors(0xFFFFEB3B).foreground).describedAs("yellow").isEqualTo(black)
        assertThat(colors(0xFFCCCCCC).foreground).describedAs("light grey").isEqualTo(black)
        assertThat(colors(0xFFAAAAAA).foreground).describedAs("mid grey").isEqualTo(white)
        assertThat(colors(0xFF1565C0).foreground).describedAs("blue").isEqualTo(white)
        assertThat(colors(0xFF000000).foreground).isEqualTo(white)
    }

    @Test
    fun withoutOwnColorsLabelsAreTheTextColorALittleLighter() {
        assertThat(colors(0xFF000000).label).isEqualTo(asLabel(white))
        assertThat(colors(0xFFFFFFFF).label).isEqualTo(asLabel(black))
    }

    @Test
    fun theOwnColorsOfThePassWin() {
        val colors = colors(0xFF000000, foreground = "rgb(10, 20, 30)", label = "#FF8000")

        assertThat(colors.foreground).isEqualTo(0xFF0A141E.toInt())
        assertThat(colors.label).isEqualTo(0xFFFF8000.toInt())
    }

    @Test
    fun withOnlyAnOwnTextColorLabelsAreThatColorALittleLighter() {
        val colors = colors(0xFFFFFFFF, foreground = "rgb(200,0,0)")

        assertThat(colors.label).isEqualTo(asLabel(0xFFC80000.toInt()))
    }

    @Test
    fun readsTheColorFormatsOfPasses() {
        assertThat(colors(0, foreground = "rgb(1,2,3)").foreground).isEqualTo(0xFF010203.toInt())
        assertThat(colors(0, foreground = "rgb( 255 , 255 , 255 )").foreground).isEqualTo(white)
        assertThat(colors(0, foreground = "#102030").foreground).isEqualTo(0xFF102030.toInt())
        assertThat(colors(0, foreground = "#80102030").foreground).isEqualTo(0x80102030.toInt())
    }

    @Test
    fun unreadableOrMissingColorsFallBack() {
        listOf(null, "", "  ", "blue", "#12", "rgb(1,2)", "rgb(300,0,0)", "#00000000").forEach { value ->
            assertThat(colors(0xFF000000, foreground = value).foreground).describedAs("$value").isEqualTo(white)
        }
    }
}
