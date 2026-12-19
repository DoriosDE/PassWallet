package org.ligi.passandroid.ui.rendering

import org.ligi.passandroid.model.pass.Pass
import kotlin.math.pow

/**
 * The colors a pass is shown in - the same in the list, on its page and in the editor: its own text and label colors
 * when it has them, else black or white text, whichever is readable on its background.
 * Colors are ARGB ints; worked out without Android classes, so they can be tested on the JVM.
 */
class PassColors(pass: Pass) {

    val background: Int = pass.accentColor

    /** the color of values and other text */
    val foreground: Int = pass.foregroundColorValue.parseColorOrNull() ?: readableForegroundFor(background)

    /** the color of labels - the text color a little lighter unless the pass has its own */
    val label: Int = pass.labelColorValue.parseColorOrNull() ?: foreground.withAlpha(LABEL_ALPHA)

    companion object {
        private const val BLACK = 0xFF000000.toInt()
        private const val WHITE = 0xFFFFFFFF.toInt()
        private const val LABEL_ALPHA = 210

        /** above this luminance black text is easier to read than white */
        private const val LIGHT_BACKGROUND_LUMINANCE = 0.55

        private val RGB_STYLE = Regex("""rgb\s*\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*\)""")
        private val HEX_STYLE = Regex("""#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})""")

        private fun readableForegroundFor(background: Int) =
            if (luminanceOf(background) > LIGHT_BACKGROUND_LUMINANCE) BLACK else WHITE

        /** relative luminance (WCAG) of the color, ignoring alpha - like ColorUtils.calculateLuminance */
        private fun luminanceOf(color: Int): Double {
            fun linear(channel: Int): Double {
                val value = channel / 255.0
                return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * linear(color shr 16 and 0xFF) +
                    0.7152 * linear(color shr 8 and 0xFF) +
                    0.0722 * linear(color and 0xFF)
        }

        private fun Int.withAlpha(alpha: Int) = (this and 0x00FFFFFF) or (alpha shl 24)

        /**
         * Reads the color formats found in passes: "rgb(r, g, b)", "#RRGGBB" and "#AARRGGBB".
         * Anything else - and fully transparent - counts as no color.
         */
        private fun String?.parseColorOrNull(): Int? {
            val text = this?.trim()?.takeIf { it.isNotEmpty() } ?: return null

            val color = RGB_STYLE.matchEntire(text)?.let { match ->
                val (red, green, blue) = match.destructured.toList().map { it.toInt() }
                if (red > 255 || green > 255 || blue > 255) return null
                BLACK or (red shl 16) or (green shl 8) or blue
            } ?: HEX_STYLE.matchEntire(text)?.let { match ->
                val hex = match.groupValues[1]
                val value = hex.toLong(16).toInt()
                if (hex.length == 6) BLACK or value else value
            }

            return color?.takeIf { it != 0 }
        }
    }
}
