package org.ligi.passandroid.ui.views

import android.content.Context
import android.graphics.Outline
import androidx.annotation.LayoutRes
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.LinearLayout
import org.ligi.passandroid.R
import org.ligi.passandroid.ui.topImageRes
import org.ligi.passandroid.model.pass.PassType

open class BaseCategoryIndicatorView @JvmOverloads constructor(context: Context, attrs: AttributeSet, @LayoutRes val layoutRes: Int = R.layout.category_indicator_base) : LinearLayout(context, attrs) {


    init {
        // rounded corners like the real pass card
        val cornerRadius = resources.getDimension(R.dimen.category_picture_corner_radius)
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, cornerRadius)
            }
        }
        clipToOutline = true
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        LayoutInflater.from(context).inflate(layoutRes, this, true)
    }

    fun setImageByCategory(category: PassType?) {
        val topImageView = findViewById<ImageView>(R.id.topImageView)
        if (category == null) {
            topImageView.visibility = View.GONE
        } else {
            topImageView.visibility = View.VISIBLE
            topImageView.setImageResource(category.topImageRes)
        }
    }

    fun setAccentColor(color: Int) = setBackgroundColor(color)
}
