package org.ligi.passandroid.ui.viewholder

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import org.ligi.passandroid.R
import org.ligi.passandroid.model.PassBitmapDefinitions
import org.ligi.passandroid.model.PassStore
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.ui.rendering.PassColors
import org.ligi.passandroid.ui.rendering.PassListAppearance
import org.ligi.passandroid.ui.getBitmap
import org.ligi.passandroid.ui.views.PassCardView

/**
 * Binds a pass to the compact wallet card of the pass list (pass_list_item.xml):
 * the logo on the left (nothing when the pass has no logo), the header field on the right.
 */
class PassListCardViewHolder(val card: MaterialCardView) : RecyclerView.ViewHolder(card) {

    private val logo = card.findViewById<ImageView>(R.id.passLogo)
    private val headerLabel = card.findViewById<TextView>(R.id.headerLabel)
    private val headerValue = card.findViewById<TextView>(R.id.headerValue)

    fun bind(pass: Pass, passStore: PassStore) {
        val appearance = PassListAppearance(pass)
        val colors = PassColors(pass)

        card.setCardBackgroundColor(colors.background)
        (card as? PassCardView)?.passType = pass.type

        val logoBitmap = pass.getBitmap(passStore, PassBitmapDefinitions.BITMAP_LOGO)
        logo.setImageBitmap(logoBitmap)
        logo.visibility = if (logoBitmap != null) View.VISIBLE else View.GONE

        headerLabel.text = appearance.headerLabel
        headerLabel.visibility = if (appearance.headerLabel.isNullOrEmpty()) View.GONE else View.VISIBLE
        headerLabel.setTextColor(colors.label)
        headerValue.text = appearance.headerValue
        headerValue.visibility = if (appearance.headerValue.isNullOrEmpty()) View.GONE else View.VISIBLE
        headerValue.setTextColor(colors.foreground)
    }
}
