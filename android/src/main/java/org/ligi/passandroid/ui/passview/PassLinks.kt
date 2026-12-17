package org.ligi.passandroid.ui.passview

import android.text.SpannableString
import android.text.method.LinkMovementMethod
import android.text.style.URLSpan
import android.text.util.Linkify
import android.widget.TextView
import androidx.core.text.util.LinkifyCompat

private const val LINK_MASK = Linkify.WEB_URLS or Linkify.EMAIL_ADDRESSES or Linkify.PHONE_NUMBERS

/** fewer digits than this are not taken as a phone number - e.g. "2/10", "Row 3/12" or a seat number */
private const val MIN_PHONE_DIGITS = 7

/** the characters a written phone number consists of besides digits, e.g. "+49 (030) 123-45/67" */
private const val PHONE_SEPARATORS = " +-/().\u00A0"

/**
 * Turns web addresses, e-mail addresses and phone numbers in [textView] into links.
 * Android takes nearly every group of digits for a possible phone number, so only those that look like
 * a real one stay a call link - see [looksLikePhoneNumber].
 */
fun linkifyPassText(textView: TextView) {
    val text = SpannableString.valueOf(textView.text)
    if (!LinkifyCompat.addLinks(text, LINK_MASK)) return

    text.getSpans(0, text.length, URLSpan::class.java)
        .filter { it.url.startsWith("tel:") }
        .filterNot { looksLikePhoneNumber(text, text.getSpanStart(it), text.getSpanEnd(it)) }
        .forEach { text.removeSpan(it) }

    if (text.getSpans(0, text.length, URLSpan::class.java).isNotEmpty()) {
        textView.text = text
        textView.movementMethod = LinkMovementMethod.getInstance()
    }
}

/**
 * Whether [text] from [start] to [end] (a number Android found) is likely a phone number: it consists only of
 * digits and the usual separators, has at least [MIN_PHONE_DIGITS] digits, and is not part of a longer word or code
 * such as "K1234567" or "1234567AB" (no letter or digit right before or after it).
 */
fun looksLikePhoneNumber(text: CharSequence, start: Int, end: Int): Boolean {
    if (start < 0 || end > text.length || start >= end) return false
    val number = text.subSequence(start, end)
    if (number.any { !it.isDigit() && it !in PHONE_SEPARATORS }) return false
    if (number.count { it.isDigit() } < MIN_PHONE_DIGITS) return false

    val before = text.getOrNull(start - 1)
    val after = text.getOrNull(end)
    return before?.isLetterOrDigit() != true && after?.isLetterOrDigit() != true
}
