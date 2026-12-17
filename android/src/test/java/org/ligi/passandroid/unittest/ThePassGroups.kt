package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.ligi.passandroid.model.ArchiveState
import org.ligi.passandroid.model.FileSystemPassStore
import org.ligi.passandroid.model.PassGrouping
import org.ligi.passandroid.model.PassListEntry
import org.ligi.passandroid.model.PassSortOrder
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.model.pass.PassType
import org.threeten.bp.ZonedDateTime

/**
 * Pass groups tested through the store ([org.ligi.passandroid.model.PassStore.groups]) on a real (temporary) directory.
 */
class ThePassGroups {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val directory by lazy { TestPassDirectory(temporaryFolder.newFolder()) }
    private val store: FileSystemPassStore by lazy { directory.newStore() }

    private val concertDay = ZonedDateTime.parse("2026-12-05T20:00:00+01:00")

    /** a pass on day [day] after the concert - so DATE_ASC sorts by [day] */
    private fun pass(id: String, day: Long, grouping: PassGrouping = PassGrouping.None) = Pass(id).apply {
        description = id
        calendarTimespan = Pass.TimeSpan(from = concertDay.plusDays(day))
        this.grouping = grouping
    }

    private fun group(key: String) = PassGrouping.InGroup(key)

    /** saves the passes into the active list */
    private fun active(vararg passes: Pass): List<Pass> {
        passes.forEach { store.save(it) }
        store.archive.setState(passes.toList(), ArchiveState.ACTIVE)
        return passes.toList()
    }

    private fun archived(vararg passes: Pass): List<Pass> {
        passes.forEach { store.save(it) }
        store.archive.setState(passes.toList(), ArchiveState.ARCHIVED)
        return passes.toList()
    }

    /** the grouping as stored - read by a fresh store, like after a restart */
    private fun storedGroupingOf(id: String) = directory.newStore().getPass(id)!!.grouping

    // reading a list

    @Test
    fun aPassGroupIsOneEntryAtThePositionOfItsFirstMember() {
        directory.sortOrder = PassSortOrder.DATE_ASC
        val (a, g1, b, g2) = active(pass("a", 1), pass("g1", 2, group("x")), pass("b", 3), pass("g2", 4, group("x")))

        assertThat(store.groups.entriesIn(ArchiveState.ACTIVE)).containsExactly(
            PassListEntry.Single(a),
            PassListEntry.Group(group("x"), listOf(g1, g2)),
            PassListEntry.Single(b),
        )
    }

    @Test
    fun theListFollowsAChangedSortOrder() {
        val (first, second, third) = active(pass("first", 1), pass("second", 2), pass("third", 3))

        directory.sortOrder = PassSortOrder.DATE_ASC
        assertThat(singlesIn(ArchiveState.ACTIVE)).containsExactly(first, second, third)

        directory.sortOrder = PassSortOrder.DATE_DESC
        assertThat(singlesIn(ArchiveState.ACTIVE)).containsExactly(third, second, first)
    }

    private fun singlesIn(state: ArchiveState) =
        store.groups.entriesIn(state).map { (it as PassListEntry.Single).pass }

    @Test
    fun passesOfDifferentListsFormNoPassGroup() {
        val (activeMember) = active(pass("active", 1, group("x")))
        archived(pass("archived", 2, group("x")))

        assertThat(store.groups.entriesIn(ArchiveState.ACTIVE)).containsExactly(PassListEntry.Single(activeMember))
        assertThat(store.groups.groupOf(activeMember)).isNull()
    }

    @Test
    fun aMemberLeftAloneInItsListIsInNoPassGroupButRejoinsWhenItsPartnerComesBack() {
        val (concert, partner) = active(pass("concert", 1, group("x")), pass("partner", 2, group("x")))

        store.archive.setState(partner, ArchiveState.ARCHIVED)

        assertThat(store.groups.groupOf(concert)).isNull()
        assertThat(store.groups.entriesIn(ArchiveState.ACTIVE)).containsExactly(PassListEntry.Single(concert))

        store.archive.setState(partner, ArchiveState.ACTIVE)

        assertThat(store.groups.groupOf(concert)!!.passes).containsOnly(concert, partner)
    }

    @Test
    fun aGroupedPassSwipesThroughItsPassGroup() {
        directory.sortOrder = PassSortOrder.DATE_ASC
        val (_, member1, _, member2) = active(
            pass("single", 1), pass("m1", 2, group("x")), pass("lonely", 3, group("y")), pass("m2", 4, group("x"))
        )

        assertThat(store.groups.swipeSetFor(member2)).containsExactly(member1, member2)
    }

    @Test
    fun aPassInNoPassGroupSwipesThroughTheOtherPassesInNone() {
        directory.sortOrder = PassSortOrder.DATE_ASC
        val (single, _, lonely, _) = active(
            pass("single", 1), pass("m1", 2, group("x")), pass("lonely", 3, group("y")), pass("m2", 4, group("x"))
        )

        assertThat(store.groups.swipeSetFor(single)).containsExactly(single, lonely)
        assertThat(store.groups.swipeSetFor(lonely)).containsExactly(single, lonely)
    }

    // grouping switched off

    @Test
    fun withGroupingOffEveryPassIsSingleAndSwipesThroughTheWholeList() {
        directory.sortOrder = PassSortOrder.DATE_ASC
        val (single, member1, member2) = active(pass("single", 1), pass("m1", 2, group("x")), pass("m2", 3, group("x")))
        directory.groupingEnabled = false

        assertThat(singlesIn(ArchiveState.ACTIVE)).containsExactly(single, member1, member2)
        assertThat(store.groups.groupOf(member1)).isNull()
        assertThat(store.groups.swipeSetFor(member1)).containsExactly(single, member1, member2)
    }

    @Test
    fun withGroupingOffNothingCanBeGroupedAndMembershipIsKept() {
        val (a, b) = active(pass("a", 1), pass("b", 2))
        val (member) = active(pass("member", 3, group("x")))
        directory.groupingEnabled = false

        assertThat(store.groups.candidatesFor(a)).isEmpty()
        assertThat(store.groups.join(a, b)).isFalse()
        assertThat(storedGroupingOf("a")).isEqualTo(PassGrouping.None)

        directory.groupingEnabled = true
        assertThat(store.groups.groupOf(member)).isNull()
        assertThat(storedGroupingOf("member")).isEqualTo(group("x"))
    }

    @Test
    fun withGroupingOffImportedPassesAreNotAutoGrouped() {
        active(ticket("existing"), ticket("imported"))
        directory.groupingEnabled = false

        assertThat(store.groups.autoGroup(listOf("imported"))).isZero()
        assertThat(storedGroupingOf("imported")).isEqualTo(PassGrouping.None)
    }

    // joining

    @Test
    fun joiningAPassInNoPassGroupStartsANewOneSavedAndAnnouncedOnce() {
        val (a, b) = active(pass("a", 1), pass("b", 2, PassGrouping.UngroupedByUser))

        val changes = countChanges(store) { assertThat(store.groups.join(a, b)).isTrue() }

        assertThat(changes).isEqualTo(1)
        assertThat(store.groups.groupOf(a)!!.passes).containsOnly(a, b)
        assertThat(storedGroupingOf("a")).isInstanceOf(PassGrouping.InGroup::class.java).isEqualTo(storedGroupingOf("b"))
    }

    @Test
    fun joiningAPassGroupAddsThePassToIt() {
        val (newcomer, _, member2) = active(pass("new", 1), pass("m1", 2, group("x")), pass("m2", 3, group("x")))

        assertThat(store.groups.join(newcomer, member2)).isTrue()

        assertThat(store.groups.groupOf(newcomer)!!.passes).hasSize(3)
        assertThat(storedGroupingOf("new")).isEqualTo(group("x"))
    }

    @Test
    fun passesOfDifferentListsCannotBeJoined() {
        val (activePass) = active(pass("active", 1))
        val (archivedPass) = archived(pass("archived", 2))

        val changes = countChanges(store) {
            assertThat(store.groups.canJoin(activePass, archivedPass)).isFalse()
            assertThat(store.groups.join(activePass, archivedPass)).isFalse()
        }

        assertThat(changes).isZero()
        assertThat(storedGroupingOf("active")).isEqualTo(PassGrouping.None)
        assertThat(storedGroupingOf("archived")).isEqualTo(PassGrouping.None)
    }

    @Test
    fun candidatesAreTheOtherEntriesOfTheSameListWithoutTheOwnPassGroup() {
        directory.sortOrder = PassSortOrder.DATE_ASC
        val (pass, ownMember, other, x1, x2) = active(
            pass("pass", 1, group("own")), pass("own", 2, group("own")),
            pass("other", 3), pass("x1", 4, group("x")), pass("x2", 5, group("x")),
        )
        archived(pass("archived", 6))

        assertThat(store.groups.candidatesFor(pass)).containsExactly(
            PassListEntry.Single(other),
            PassListEntry.Group(group("x"), listOf(x1, x2)),
        )
        assertThat(store.groups.candidatesFor(other)).containsExactly(
            PassListEntry.Group(group("own"), listOf(pass, ownMember)),
            PassListEntry.Group(group("x"), listOf(x1, x2)),
        )
    }

    // taking passes out of a pass group

    @Test
    fun ungroupingTakesPassesOutForGoodAndIsAnnouncedOnce() {
        val passes = active(pass("m1", 1, group("x")), pass("m2", 2, group("x")), pass("m3", 3, group("x")))

        val changes = countChanges(store) { store.groups.ungroup(passes) }

        assertThat(changes).isEqualTo(1)
        assertThat(passes.map { storedGroupingOf(it.id) }).containsOnly(PassGrouping.UngroupedByUser)
        assertThat(store.groups.entriesIn(ArchiveState.ACTIVE)).hasSize(3)
    }

    @Test
    fun undoingUngroupingRestoresThePreviousMembershipAnnouncedOnce() {
        val (m1, m2, other) = active(
            pass("m1", 1, group("x")), pass("m2", 2, group("x")), pass("other", 3, PassGrouping.None)
        )
        val undo = store.groups.ungroup(listOf(m1, m2, other))

        val changes = countChanges(store) { undo.undo() }

        assertThat(changes).isEqualTo(1)
        assertThat(store.groups.groupOf(m1)!!.passes).containsOnly(m1, m2)
        assertThat(storedGroupingOf("m2")).isEqualTo(group("x"))
        assertThat(storedGroupingOf("other")).isEqualTo(PassGrouping.None)
    }

    @Test
    fun takingTheLastButOneMemberOutLeavesNoPassGroup() {
        val (m1, m2) = active(pass("m1", 1, group("x")), pass("m2", 2, group("x")))

        store.groups.ungroup(listOf(m1))

        assertThat(store.groups.groupOf(m2)).isNull()
    }

    // auto-grouping of imported passes

    private fun ticket(id: String) = Pass(id).apply {
        passIdent = "pass.com.tickets"
        description = "Concert ticket"
        calendarTimespan = Pass.TimeSpan(from = concertDay)
        type = PassType.EVENT
    }

    @Test
    fun anImportedPassJoinsAMatchingActivePassAnnouncedOnce() {
        active(ticket("existing"), ticket("imported"))

        var grouped = 0
        val changes = countChanges(store) { grouped = store.groups.autoGroup(listOf("imported")) }

        assertThat(grouped).isEqualTo(1)
        assertThat(changes).isEqualTo(1)
        assertThat(storedGroupingOf("imported")).isInstanceOf(PassGrouping.InGroup::class.java)
            .isEqualTo(storedGroupingOf("existing"))
    }

    @Test
    fun anImportedPassDoesNotJoinAnArchivedPass() {
        archived(ticket("archived"))
        active(ticket("imported"))

        assertThat(store.groups.autoGroup(listOf("imported"))).isZero()
        assertThat(storedGroupingOf("imported")).isEqualTo(PassGrouping.None)
    }

    @Test
    fun withNothingToGroupNothingIsAnnounced() {
        active(ticket("imported"))

        assertThat(countChanges(store) { store.groups.autoGroup(listOf("imported")) }).isZero()
    }

    @Test
    fun countingSeesEveryAnnouncement() {
        assertThat(countChanges(store) {
            store.save(pass("a", 1))
            store.save(pass("b", 2))
        }).isEqualTo(2)
    }
}
