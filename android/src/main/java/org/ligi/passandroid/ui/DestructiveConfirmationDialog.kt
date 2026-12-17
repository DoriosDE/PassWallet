package org.ligi.passandroid.ui

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.graphics.drawable.toDrawable
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.ligi.passandroid.R

fun Activity.showDestructiveConfirmationDialog(
    @StringRes titleRes: Int,
    message: CharSequence,
    @StringRes confirmTextRes: Int,
    @DrawableRes iconRes: Int = R.drawable.ic_action_delete,
    checkboxText: CharSequence? = null,
    checkboxChecked: Boolean = false,
    onConfirm: (checkboxChecked: Boolean) -> Unit
) = showConfirmationDialog(
    titleRes = titleRes,
    message = message,
    confirmTextRes = confirmTextRes,
    iconRes = iconRes,
    destructive = true,
    checkboxText = checkboxText,
    checkboxChecked = checkboxChecked,
    onConfirm = onConfirm,
)

/**
 * Asks to confirm an action, in the look of the destructive confirmation but in the app colors instead of red
 * unless [destructive]. [onCancel] runs when the dialog is left without confirming (button, back or tap outside).
 */
fun Activity.showConfirmationDialog(
    @StringRes titleRes: Int,
    message: CharSequence,
    @StringRes confirmTextRes: Int,
    @DrawableRes iconRes: Int,
    destructive: Boolean = false,
    @StringRes cancelTextRes: Int = android.R.string.cancel,
    checkboxText: CharSequence? = null,
    checkboxChecked: Boolean = false,
    onCancel: () -> Unit = {},
    onConfirm: (checkboxChecked: Boolean) -> Unit
) {
    val view = LayoutInflater.from(this).inflate(R.layout.dialog_destructive_confirmation, null)
    view.findViewById<ImageView>(R.id.confirmationIcon).apply {
        setImageResource(iconRes)
        if (!destructive) {
            backgroundTintList = ColorStateList.valueOf(getColor(R.color.edit_action_background))
            imageTintList = ColorStateList.valueOf(getColor(R.color.edit_action_text))
        }
    }
    view.findViewById<TextView>(R.id.confirmationTitle).setText(titleRes)
    view.findViewById<TextView>(R.id.confirmationMessage).text = message

    val checkBox = view.findViewById<CheckBox>(R.id.sourceDeleteCheckbox)
    if (checkboxText == null) {
        checkBox.visibility = View.GONE
    } else {
        checkBox.visibility = View.VISIBLE
        checkBox.text = checkboxText
        checkBox.isChecked = checkboxChecked
    }

    val dialog = MaterialAlertDialogBuilder(this)
        .setView(view)
        .setOnCancelListener { onCancel() }
        .create()

    view.findViewById<MaterialButton>(R.id.confirmationCancel).apply {
        setText(cancelTextRes)
        setOnClickListener { dialog.cancel() }
    }
    view.findViewById<MaterialButton>(R.id.confirmationConfirm).apply {
        setText(confirmTextRes)
        if (!destructive) {
            backgroundTintList = ColorStateList.valueOf(getColor(R.color.secondary))
            rippleColor = ColorStateList.valueOf(getColor(R.color.accent))
        }
        setOnClickListener {
            onConfirm(checkBox.isChecked)
            dialog.dismiss()
        }
    }

    dialog.setOnShowListener {
        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
    }
    dialog.show()
}
