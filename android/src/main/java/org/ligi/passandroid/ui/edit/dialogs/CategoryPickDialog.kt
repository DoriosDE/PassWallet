package org.ligi.passandroid.ui.edit.dialogs

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import com.google.android.material.bottomsheet.BottomSheetDialog
import org.ligi.passandroid.databinding.CategoryPickSheetBinding
import org.ligi.passandroid.databinding.ItemCategoryPickBinding
import org.ligi.passandroid.databinding.ItemTransitOptionBinding
import org.ligi.passandroid.ui.labelRes
import org.ligi.passandroid.model.PassBitmapDefinitions
import org.ligi.passandroid.model.PassStore
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.model.pass.BoardingTransitType
import org.ligi.passandroid.model.pass.PassType
import org.ligi.passandroid.ui.rendering.BoardingTransitIcon
import org.ligi.passandroid.ui.getBitmap

private val PassType.isBoarding get() = this == PassType.BOARDING || this == PassType.PKBOARDING

/** an imported boarding pass (PKBOARDING) is shown as the boarding pass category */
private fun PassType.isSameCategoryAs(category: PassType) = this == category || (isBoarding && category.isBoarding)

private val passTypes = arrayOf(PassType.BOARDING, PassType.EVENT, PassType.GENERIC, PassType.LOYALTY, PassType.VOUCHER, PassType.COUPON)

fun showCategoryPickDialog(context: Context, pass: Pass, passStore: PassStore, refreshCallback: () -> Unit) {
    val dialog = BottomSheetDialog(context)
    val binding = CategoryPickSheetBinding.inflate(LayoutInflater.from(context))
    dialog.setContentView(binding.root)

    val iconBitmap = pass.getBitmap(passStore, PassBitmapDefinitions.BITMAP_ICON)
        ?: pass.getBitmap(passStore, PassBitmapDefinitions.BITMAP_LOGO)

    val rows = passTypes.associateWith { type ->
        ItemCategoryPickBinding.inflate(LayoutInflater.from(context), binding.categoryOptions, false)
    }

    // the boarding pass row: the category picture shows the transit symbol, the transit types open below the row
    fun updateRows() {
        rows.forEach { (type, row) ->
            row.categoryView.setCategory(type, pass.boardingTransitType)
            row.categorySelectedCheck.visibility = if (pass.type.isSameCategoryAs(type)) View.VISIBLE else View.GONE
        }
        rows[PassType.BOARDING]?.let { row ->
            row.transitOptions.visibility = if (pass.type.isBoarding) View.VISIBLE else View.GONE
            row.transitOptions.children.forEachIndexed { index, option ->
                option.isSelected = BoardingTransitType.entries[index] == pass.boardingTransitType
            }
        }
    }

    rows.forEach { (type, row) ->
        row.categoryView.setAccentColor(pass.accentColor)
        iconBitmap?.let { row.categoryView.setIcon(it) }
        row.navCategoryLabel.setText(type.labelRes)
        row.root.setOnClickListener {
            if (type == PassType.BOARDING) {
                // a boarding pass also needs its transit type - the sheet stays open to choose it
                if (!pass.type.isBoarding) {
                    pass.type = type
                    refreshCallback.invoke()
                }
                updateRows()
            } else {
                pass.type = type
                refreshCallback.invoke()
                dialog.dismiss()
            }
        }
        binding.categoryOptions.addView(
            row.root,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
    }

    rows[PassType.BOARDING]?.let { row ->
        BoardingTransitType.entries.forEach { transitType ->
            val option = ItemTransitOptionBinding.inflate(LayoutInflater.from(context), row.transitOptions, true)
            option.transitOptionIcon.setImageResource(BoardingTransitIcon.drawableFor(transitType))
            option.transitOptionLabel.setText(BoardingTransitIcon.labelFor(transitType))
            option.root.setOnClickListener {
                // keep the kind of boarding pass (imported or self-made), only the transit type changes
                if (!pass.type.isBoarding) pass.type = PassType.BOARDING
                pass.boardingTransitType = transitType
                refreshCallback.invoke()
                dialog.dismiss()
            }
        }
    }

    updateRows()

    dialog.show()
}
