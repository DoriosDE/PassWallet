package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.ligi.passandroid.model.PassGroupRules
import org.ligi.passandroid.model.PassGrouping
import org.ligi.passandroid.model.pass.Pass

private fun pass(id: String, groupKey: String? = null) = Pass(id).apply {
    grouping = groupKey?.let { PassGrouping.InGroup(it) } ?: PassGrouping.None
}

class ThePassGrouping {

    @Test
    fun passbookGroupingNeedsGroupingIdentifier() {
        assertThat(PassGrouping.fromPassbook("pass.com.example", null)).isEqualTo(PassGrouping.None)
        assertThat(PassGrouping.fromPassbook("pass.com.example", " ")).isEqualTo(PassGrouping.None)
        assertThat(PassGrouping.fromPassbook("pass.com.example", "event-42"))
            .isInstanceOf(PassGrouping.InGroup::class.java)
            .isEqualTo(PassGrouping.fromPassbook("pass.com.example", "event-42"))
        assertThat(PassGrouping.fromPassbook("pass.com.example", "event-42"))
            .isNotEqualTo(PassGrouping.fromPassbook("pass.com.other", "event-42"))
    }

    @Test
    fun updatedPassKeepsTheGroupingOfThePreviousVersion() {
        val updated = pass("p")

        PassGroupRules.keepGroupingAfterUpdate(PassGrouping.InGroup("x"), updated)
        assertThat(updated.grouping).isEqualTo(PassGrouping.InGroup("x"))

        val updatedAfterUngroup = pass("q")
        PassGroupRules.keepGroupingAfterUpdate(PassGrouping.UngroupedByUser, updatedAfterUngroup)
        assertThat(updatedAfterUngroup.grouping).isEqualTo(PassGrouping.UngroupedByUser)
    }

    @Test
    fun updatedPassWithOwnPassbookGroupKeepsIt() {
        val updated = pass("p", "from-passbook")

        val changed = PassGroupRules.keepGroupingAfterUpdate(PassGrouping.InGroup("x"), updated)

        assertThat(changed).isFalse()
        assertThat(updated.grouping).isEqualTo(PassGrouping.InGroup("from-passbook"))
    }
}
