package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.ligi.passandroid.model.ArchiveState
import org.ligi.passandroid.model.FileSystemPassStore
import org.ligi.passandroid.model.PassGrouping
import org.ligi.passandroid.model.PassPages
import org.ligi.passandroid.model.PassSortOrder
import org.ligi.passandroid.model.pass.Pass
import org.threeten.bp.ZonedDateTime

/**
 * What the pass view shows ([org.ligi.passandroid.model.PassGroups.pagesFor]), tested through the store
 * on a real (temporary) directory.
 */
class ThePassPages {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val directory by lazy { TestPassDirectory(temporaryFolder.newFolder()).apply { sortOrder = PassSortOrder.DATE_ASC } }
    private val store: FileSystemPassStore by lazy { directory.newStore() }

    private val day = ZonedDateTime.parse("2026-12-05T20:00:00+01:00")

    /** a pass on [dayOffset] days after [day] - so DATE_ASC sorts by [dayOffset] */
    private fun pass(id: String, dayOffset: Long, grouping: PassGrouping = PassGrouping.None) = Pass(id).apply {
        description = id
        calendarTimespan = Pass.TimeSpan(from = day.plusDays(dayOffset))
        this.grouping = grouping
    }

    private val group = PassGrouping.InGroup("x")

    private fun active(vararg passes: Pass): List<Pass> {
        passes.forEach { store.save(it) }
        store.archive.setState(passes.toList(), ArchiveState.ACTIVE)
        return passes.toList()
    }

    private fun showing(passId: String) = store.groups.pagesFor(passId) as PassPages.Showing

    private fun ids(pages: PassPages.Showing) = pages.passes.map { it.id }

    @Test
    fun aPassInAPassGroupShowsItsGroupWithItsPosition() {
        active(pass("single", 1), pass("m1", 2, group), pass("m2", 3, group))

        val pages = showing("m2")

        assertThat(ids(pages)).containsExactly("m1", "m2")
        assertThat(pages.position).isEqualTo(1)
        assertThat(pages.current.id).isEqualTo("m2")
        assertThat(pages.groupPosition).isEqualTo(PassPages.GroupPosition(number = 2, count = 2))
    }

    @Test
    fun aPassInNoPassGroupShowsTheOtherPassesInNoneWithoutGroupPosition() {
        active(pass("a", 1), pass("m1", 2, group), pass("b", 3), pass("m2", 4, group))

        val pages = showing("b")

        assertThat(ids(pages)).containsExactly("a", "b")
        assertThat(pages.position).isEqualTo(1)
        assertThat(pages.groupPosition).isNull()
    }

    @Test
    fun swipingMovesTheCurrentPassAndTheGroupPosition() {
        active(pass("m1", 1, group), pass("m2", 2, group), pass("m3", 3, group))

        val swiped = showing("m1").at(2)

        assertThat(swiped.current.id).isEqualTo("m3")
        assertThat(swiped.groupPosition).isEqualTo(PassPages.GroupPosition(number = 3, count = 3))
    }

    @Test
    fun swipingOutsideThePagesKeepsThePosition() {
        active(pass("a", 1), pass("b", 2))

        val pages = showing("a")

        assertThat(pages.at(5)).isEqualTo(pages)
        assertThat(pages.at(-1)).isEqualTo(pages)
    }

    @Test
    fun aDeletedPassIsGone() {
        active(pass("a", 1), pass("b", 2))
        store.delete("a")

        assertThat(store.groups.pagesFor("a")).isEqualTo(PassPages.Gone)
        assertThat(store.groups.pagesFor("never-there")).isEqualTo(PassPages.Gone)
    }

    /** the crash fixed in 871a9a3: the pass view kept swiping through passes from before the change */
    @Test
    fun aPassThatJoinedAPassGroupMeanwhileShowsItsNewGroup() {
        val (a, _, c) = active(pass("a", 1), pass("b", 2), pass("c", 3))
        assertThat(ids(showing("a"))).containsExactly("a", "b", "c")

        store.groups.join(a, c)

        val pages = showing("a")
        assertThat(ids(pages)).containsExactly("a", "c")
        assertThat(pages.position).isEqualTo(0)
        assertThat(pages.groupPosition).isEqualTo(PassPages.GroupPosition(number = 1, count = 2))
    }

    @Test
    fun aPassMovedToTheArchiveShowsTheArchive() {
        val (a) = active(pass("a", 1), pass("b", 2))
        store.save(pass("old", 0))
        store.archive.setState(store.getPass("old")!!, ArchiveState.ARCHIVED)

        store.archive.setState(a, ArchiveState.ARCHIVED)

        assertThat(ids(showing("a"))).containsExactly("old", "a")
    }

    @Test
    fun withGroupingOffThereIsNoGroupPosition() {
        active(pass("single", 1), pass("m1", 2, group), pass("m2", 3, group))
        directory.groupingEnabled = false

        val pages = showing("m2")

        assertThat(ids(pages)).containsExactly("single", "m1", "m2")
        assertThat(pages.groupPosition).isNull()
    }

    @Test
    fun theListIsWorkedOutOnlyOnce() {
        active(pass("single", 1), pass("m1", 2, group), pass("m2", 3, group))
        directory.sortOrderReads = 0

        showing("m2")

        assertThat(directory.sortOrderReads).isEqualTo(1)
    }
}
