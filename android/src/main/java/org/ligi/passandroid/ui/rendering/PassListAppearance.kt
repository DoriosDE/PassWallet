package org.ligi.passandroid.ui.rendering

import android.graphics.Color
import androidx.core.graphics.ColorUtils
import org.ligi.kaxt.parseColor
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.model.pass.PassField
import org.ligi.passandroid.templates.APP
import org.threeten.bp.format.DateTimeFormatter
import org.threeten.bp.format.FormatStyle

/**
 * What a pass card in the list shows: the logo on the left and the most important
 * header field (label + value) on the right, in the colors the pass defines - like a wallet card.
 * A pass made in this app shows its title (and date) there instead.
 */
class PassListAppearance(private val pass: Pass) {

    val backgroundColor: Int get() = pass.accentColor

    val foregroundColor: Int by lazy {
        pass.foregroundColorValue.parseColorOrNull() ?: readableForegroundFor(backgroundColor)
    }

    val labelColor: Int by lazy {
        pass.labelColorValue.parseColorOrNull() ?: ColorUtils.setAlphaComponent(foregroundColor, 200)
    }

    private val headerField: PassField? by lazy {
        pass.visibleField("headerFields") ?: pass.visibleField("secondaryFields")
    }

    private val date: String? by lazy {
        pass.calendarTimespan?.from?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }

    /**
     * The title of a pass made in this app - such a pass has no header fields (fields added in the editor
     * belong to no field group), so the card shows its title instead.
     */
    private val ownPassTitle: String? by lazy {
        pass.description?.cleaned()?.takeIf { pass.app == APP && headerField == null }
    }

    /** the label of the header field - for a pass made in this app its title above its date */
    val headerLabel: String? by lazy {
        headerField?.label?.cleaned() ?: ownPassTitle?.takeIf { date != null }
    }

    /** the value of the header field, else the date of the pass - for a pass made in this app else its title */
    val headerValue: String? by lazy {
        headerField?.value?.cleaned() ?: date ?: ownPassTitle
    }

    companion object {
        fun readableForegroundFor(backgroundColor: Int) =
            if (ColorUtils.calculateLuminance(backgroundColor) > 0.55) Color.BLACK else Color.WHITE

        private fun Pass.visibleField(hint: String) =
            fields.firstOrNull { !it.hide && it.hint == hint && !it.value.isNullOrBlank() }

        private fun String.cleaned() = trim().replace(Regex("\\s+"), " ").takeIf { it.isNotEmpty() }

        private fun String?.parseColorOrNull(): Int? {
            if (this.isNullOrBlank()) return null
            val parsed = parseColor(Color.TRANSPARENT)
            return parsed.takeIf { it != Color.TRANSPARENT }
        }
    }
}
