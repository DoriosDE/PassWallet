package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.ligi.passandroid.ui.passview.looksLikePhoneNumber

class ThePhoneNumberLinks {

    /** whether [number] inside [text] counts as a phone number */
    private fun isPhone(text: String, number: String = text): Boolean {
        val start = text.indexOf(number)
        return looksLikePhoneNumber(text, start, start + number.length)
    }

    @Test
    fun realPhoneNumbersAreKept() {
        assertThat(isPhone("030/123456")).isTrue()
        assertThat(isPhone("+49 171 1234567")).isTrue()
        assertThat(isPhone("(0221) 12-34-56")).isTrue()
    }

    @Test
    fun phoneNumberInATextIsKept() {
        assertThat(isPhone("Bei Fragen rufen Sie 0800 123456 an.", "0800 123456")).isTrue()
    }

    @Test
    fun shortNumbersAreNoPhoneNumbers() {
        assertThat(isPhone("2/10")).isFalse()
        assertThat(isPhone("Reihe 3/12", "3/12")).isFalse()
        assertThat(isPhone("123456")).isFalse()
    }

    @Test
    fun numbersWithLettersAreNoPhoneNumbers() {
        assertThat(isPhone("12345AB678")).isFalse()
    }

    @Test
    fun numbersThatArePartOfACodeAreNoPhoneNumbers() {
        assertThat(isPhone("K1234567", "1234567")).isFalse()
        assertThat(isPhone("1234567AB", "1234567")).isFalse()
    }

    @Test
    fun numberNextToASeparatorIsKept() {
        assertThat(isPhone("Tel.: 0123-456789", "0123-456789")).isTrue()
    }
}
