package org.ligi.passandroid.ui.views

import android.content.Context
import android.graphics.Bitmap
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import org.ligi.passandroid.R
import org.ligi.passandroid.model.pass.BoardingTransitType
import org.ligi.passandroid.model.pass.PassType
import org.ligi.passandroid.ui.rendering.BoardingTransitIcon

class CategoryIndicatorViewWithIcon(context: Context, attrs: AttributeSet) : BaseCategoryIndicatorView(context, attrs, R.layout.category_indicator) {

    fun setIcon(iconBitmap: Bitmap) {
        findViewById<ImageView>(R.id.iconImageView).setImageBitmap(iconBitmap)
    }

    /** the picture of [category] - for boarding passes with the symbol of [transitType] between its notches */
    fun setCategory(category: PassType, transitType: BoardingTransitType) {
        setImageByCategory(category)
        val transitIconView = findViewById<ImageView>(R.id.transitIconView)
        if (category == PassType.BOARDING || category == PassType.PKBOARDING) {
            transitIconView.setImageResource(BoardingTransitIcon.drawableFor(transitType))
            transitIconView.visibility = View.VISIBLE
        } else {
            transitIconView.visibility = View.GONE
        }
    }
}
