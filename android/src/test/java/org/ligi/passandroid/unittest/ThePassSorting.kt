package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Before
import org.junit.Test
import org.ligi.passandroid.model.PassSortOrder
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.model.pass.PassType
import org.threeten.bp.ZonedDateTime
import java.util.*

class ThePassSorting {

    private val pass1 = Pass("ID1")
    private val pass2 = Pass("ID2")
    private val pass3 = Pass("ID3")
    private val pass4 = Pass("ID4")
    private val pass5 = Pass("ID5")

    private lateinit var passList: List<Pass>

    @Before
    fun init() {
        pass1.calendarTimespan = Pass.TimeSpan(ZonedDateTime.now().minusHours(5))
        pass3.calendarTimespan = Pass.TimeSpan(ZonedDateTime.now().plusHours(1))
        pass2.calendarTimespan = Pass.TimeSpan(ZonedDateTime.now().plusHours(2))
        pass5.validTimespans = listOf(Pass.TimeSpan(ZonedDateTime.now().plusHours(3)))

        pass1.type = PassType.GENERIC
        pass2.type = PassType.EVENT
        pass3.type = PassType.GENERIC
        pass4.type = PassType.GENERIC
        pass5.type = PassType.EVENT

        passList = mutableListOf(pass1, pass2, pass3, pass4, pass5)
    }

    @Test
    fun testDESC() {
        Collections.sort(passList, PassSortOrder.DATE_DESC.comparator())

        assertThat(passList).containsExactly(pass4, pass5, pass2, pass3, pass1)
    }

    @Test
    fun testASC() {
        Collections.sort(passList, PassSortOrder.DATE_ASC.comparator())

        assertThat(passList).containsExactly(pass1, pass3, pass2, pass5, pass4)
    }

    @Test
    fun testDIFF() {
        Collections.sort(passList, PassSortOrder.DATE_DIFF.comparator())

        assertThat(passList).containsExactly(pass3, pass2, pass5, pass1, pass4)
    }

    @Test
    fun testTYPE() {
        Collections.sort(passList, PassSortOrder.TYPE.comparator())

        assertThat(passList).containsExactly(pass1, pass3, pass4, pass2, pass5)
    }

    @Test
    fun readsTheStoredSortOrder() {
        assertThat(PassSortOrder.entries.map { PassSortOrder.fromPreferenceValue(it.preferenceValue) })
            .containsExactlyElementsOf(PassSortOrder.entries)
    }

    @Test
    fun fallsBackToNewestFirstForUnknownStoredValues() {
        assertThat(PassSortOrder.fromPreferenceValue(42)).isEqualTo(PassSortOrder.DATE_DESC)
        assertThat(PassSortOrder.fromPreferenceValue(null)).isEqualTo(PassSortOrder.DATE_DESC)
    }
}
