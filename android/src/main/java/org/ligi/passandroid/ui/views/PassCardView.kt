package org.ligi.passandroid.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Region
import android.os.Build
import android.util.AttributeSet
import com.google.android.material.R as MaterialR
import com.google.android.material.card.MaterialCardView
import com.google.android.material.shape.EdgeTreatment
import com.google.android.material.shape.ShapeAppearancePathProvider
import com.google.android.material.shape.ShapePath
import com.google.android.material.shape.TriangleEdgeTreatment
import kotlin.math.asin
import org.ligi.passandroid.model.pass.PassType

/**
 * A pass card whose outline shows the category of the pass, like the category pictures (cat_*.png):
 * boarding pass - a notch on the left and the right edge, event ticket - a notch at the top,
 * coupon - a V notch at the top, store card - a slot to hang it on a strap, voucher - a punched hole,
 * any other pass - the plain card.
 * Notches and holes are see-through: behind them shows what lies behind the card. Their sizes are fixed (not
 * relative to the card), so they look the same on the small cards of the list and the big card of the pass view.
 */
class PassCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = MaterialR.attr.materialCardViewStyle,
) : MaterialCardView(context, attrs, defStyleAttr) {

    /** the category whose outline the card shows - null for the plain card */
    var passType: PassType? = null
        set(value) {
            if (field == value) return
            field = value
            updateShape()
        }

    private val density = resources.displayMetrics.density

    /** the hole of store cards and vouchers, in view coordinates - null when the card has none */
    private var holePath: Path? = null

    private val holeOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    /** the outline of the card with its notches, to keep the content inside - null for the plain card */
    private var contentClipPath: Path? = null

    init {
        // the card would pad its content by the corner radius as soon as its outline is no plain rounded rectangle -
        // the content is clipped to the outline in dispatchDraw instead
        preventCornerOverlap = false
    }

    override fun setRadius(radius: Float) {
        super.setRadius(radius)
        updateShape()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updatePaths()
    }

    private fun updateShape() {
        // called by the super constructor (setRadius) before the fields are set
        @Suppress("SENSELESS_COMPARISON")
        if (holeOutlinePaint == null) return

        val builder = shapeAppearanceModel.toBuilder()
            .setTopEdge(EdgeTreatment())
            .setLeftEdge(EdgeTreatment())
            .setRightEdge(EdgeTreatment())
        when (passType) {
            PassType.BOARDING, PassType.PKBOARDING -> {
                // the notches sit at the same height on both sides - edges run clockwise, the left one upwards
                val fromTop = dp(BOARDING_NOTCH_CENTER_FROM_TOP_DP) - radius
                val width = dp(BOARDING_NOTCH_WIDTH_DP)
                val depth = dp(BOARDING_NOTCH_DEPTH_DP)
                builder.setRightEdge(ArcNotchEdge(width, depth) { fromTop })
                builder.setLeftEdge(ArcNotchEdge(width, depth) { length -> length - fromTop })
            }
            PassType.EVENT -> builder.setTopEdge(ArcNotchEdge(dp(EVENT_NOTCH_WIDTH_DP), dp(EVENT_NOTCH_DEPTH_DP)) { length -> length / 2 })
            PassType.COUPON -> builder.setTopEdge(TriangleEdgeTreatment(dp(COUPON_NOTCH_DEPTH_DP), true))
            else -> Unit
        }
        shapeAppearanceModel = builder.build()
        updatePaths()
    }

    private fun updatePaths() {
        contentClipPath = if (passType in NOTCHED_TYPES && width > 0) {
            Path().also { ShapeAppearancePathProvider().calculatePath(shapeAppearanceModel, 1f, RectF(0f, 0f, width.toFloat(), height.toFloat()), it) }
        } else {
            null
        }

        val centerX = width / 2f
        holePath = when (passType) {
            PassType.LOYALTY -> Path().apply {
                val halfWidth = dp(STORE_CARD_SLOT_WIDTH_DP) / 2
                val top = dp(STORE_CARD_SLOT_TOP_DP)
                val height = dp(STORE_CARD_SLOT_HEIGHT_DP)
                addRoundRect(centerX - halfWidth, top, centerX + halfWidth, top + height, height / 2, height / 2, Path.Direction.CW)
                // the small round tab above the middle of the slot - merged, so the outline goes around both as one
                val tab = Path().apply { addCircle(centerX, top, dp(STORE_CARD_SLOT_TAB_RADIUS_DP), Path.Direction.CW) }
                op(tab, Path.Op.UNION)
            }
            PassType.VOUCHER -> Path().apply {
                val radius = dp(VOUCHER_HOLE_RADIUS_DP)
                addCircle(centerX, dp(VOUCHER_HOLE_CENTER_FROM_TOP_DP), radius, Path.Direction.CW)
            }
            else -> null
        }
        invalidate()
    }

    override fun draw(canvas: Canvas) {
        val hole = holePath
        if (hole == null || width == 0) {
            super.draw(canvas)
            return
        }

        val saveCount = canvas.save()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            canvas.clipOutPath(hole)
        } else {
            @Suppress("DEPRECATION")
            canvas.clipPath(hole, Region.Op.DIFFERENCE)
        }
        super.draw(canvas)
        canvas.restoreToCount(saveCount)

        // the hole gets the same outline as the card
        if (strokeWidth > 0) {
            holeOutlinePaint.strokeWidth = strokeWidth.toFloat()
            holeOutlinePaint.color = strokeColorStateList?.getColorForState(drawableState, strokeColor) ?: strokeColor
            canvas.drawPath(hole, holeOutlinePaint)
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        val clip = contentClipPath
        if (clip == null) {
            super.dispatchDraw(canvas)
            return
        }
        val saveCount = canvas.save()
        canvas.clipPath(clip)
        super.dispatchDraw(canvas)
        canvas.restoreToCount(saveCount)
    }

    private fun dp(value: Float) = value * density

    /**
     * A flat round notch [width] wide and [depth] deep cut into the edge, its middle [centerAt] (edge length ->) from the
     * start of the edge: an arc of a circle that meets the edge with a crisp corner, like the notch of a ticket.
     */
    private class ArcNotchEdge(
        private val width: Float,
        private val depth: Float,
        private val centerAt: (Float) -> Float,
    ) : EdgeTreatment() {
        override fun getEdgePath(length: Float, center: Float, interpolation: Float, shapePath: ShapePath) {
            val halfWidth = width / 2 * interpolation
            val notchDepth = depth * interpolation
            // while the card is still (too) small, e.g. before it is laid out, the edge stays straight
            if (halfWidth <= 0f || notchDepth <= 0f || length <= 2 * halfWidth) {
                shapePath.lineTo(length, 0f)
                return
            }
            val middle = centerAt(length).coerceIn(halfWidth, length - halfWidth)
            // the circle through both ends of the notch and its deepest point - its center lies outside the card
            val radius = (halfWidth * halfWidth + notchDepth * notchDepth) / (2 * notchDepth)
            val centerY = notchDepth - radius
            // positive y (90 degrees) points into the card; the arc runs from the start of the notch to its end
            val rimAngle = Math.toDegrees(asin(-centerY / radius).toDouble()).toFloat()
            shapePath.lineTo(middle - halfWidth, 0f)
            shapePath.addArc(middle - radius, centerY - radius, middle + radius, centerY + radius, 180f - rimAngle, -(180f - 2 * rimAngle))
            shapePath.lineTo(length, 0f)
        }
    }

    private companion object {
        /** the types whose outline has notches - the others are a plain rounded rectangle, maybe with a hole */
        val NOTCHED_TYPES = setOf(PassType.BOARDING, PassType.PKBOARDING, PassType.EVENT, PassType.COUPON)

        const val BOARDING_NOTCH_WIDTH_DP = 36f
        const val BOARDING_NOTCH_DEPTH_DP = 14f
        const val BOARDING_NOTCH_CENTER_FROM_TOP_DP = 38f
        const val EVENT_NOTCH_WIDTH_DP = 72f
        const val EVENT_NOTCH_DEPTH_DP = 20f
        const val COUPON_NOTCH_DEPTH_DP = 18f
        const val STORE_CARD_SLOT_WIDTH_DP = 84f
        const val STORE_CARD_SLOT_HEIGHT_DP = 11f
        const val STORE_CARD_SLOT_TOP_DP = 16f
        const val STORE_CARD_SLOT_TAB_RADIUS_DP = 7f
        const val VOUCHER_HOLE_RADIUS_DP = 13f
        const val VOUCHER_HOLE_CENTER_FROM_TOP_DP = 26f
    }
}
