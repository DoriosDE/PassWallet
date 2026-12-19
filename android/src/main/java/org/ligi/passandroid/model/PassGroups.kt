package org.ligi.passandroid.model

import org.ligi.passandroid.model.pass.Pass

/**
 * The pass groups of a [PassStore]: how a list (active or archive) is shown, which passes form a pass group,
 * and joining, leaving and auto-grouping.
 *
 * A pass group is formed by at least two passes of the same list that share their group membership. A pass whose
 * membership no other pass of its list shares is in no pass group, but keeps its membership, so it rejoins when
 * a partner comes back to its list.
 *
 * The sort order and the grouping setting are read from [settings] on every call. With grouping switched off every
 * pass is shown on its own and nothing is grouped - stored memberships stay untouched for when it is switched on again.
 *
 * @param saveAll writes the changed passes and announces the change once (nothing for an empty collection)
 */
class PassGroups(
    private val passStore: PassStore,
    private val settings: Settings,
    private val saveAll: (Collection<Pass>) -> Unit,
) {

    /** puts back what [ungroup] changed */
    fun interface Undo {
        fun undo()
    }

    private val isEnabled get() = settings.isGroupingEnabled()

    private fun listStateOf(pass: Pass) = passStore.archive.stateOf(pass)

    /** the passes of the list in sort order, the members of a pass group collapsed into one entry where the first one is */
    fun entriesIn(state: ArchiveState): List<PassListEntry> {
        val passes = passStore.archive.passesIn(state).sortedWith(settings.getSortOrder().comparator())
        return if (isEnabled) PassGroupRules.group(passes) else passes.map { PassListEntry.Single(it) }
    }

    /** the pass group [pass] is in - null when it is in none of its list or grouping is switched off */
    fun groupOf(pass: Pass): PassListEntry.Group? = groupOf(pass, entriesIn(listStateOf(pass)))

    private fun groupOf(pass: Pass, entries: List<PassListEntry>) = entries
        .filterIsInstance<PassListEntry.Group>()
        .firstOrNull { group -> group.passes.any { it.id == pass.id } }

    /**
     * The passes to swipe through while looking at [pass]: its pass group, or - when it is in none -
     * the passes of its list that are in no pass group either. In sort order.
     */
    fun swipeSetFor(pass: Pass): List<Pass> = swipeSetFor(pass, entriesIn(listStateOf(pass)))

    private fun swipeSetFor(pass: Pass, entries: List<PassListEntry>): List<Pass> =
        groupOf(pass, entries)?.passes ?: entries.filterIsInstance<PassListEntry.Single>().map { it.pass }

    /**
     * What the pass view shows for the pass with [passId], read anew from the store: the passes to swipe through
     * (see [swipeSetFor]) and where it is among them - [PassPages.Gone] when the pass no longer exists.
     */
    fun pagesFor(passId: String): PassPages {
        val pass = passStore.getPass(passId) ?: return PassPages.Gone
        // the list is worked out once for both: the passes to swipe through and whether they are a pass group
        val entries = entriesIn(listStateOf(pass))
        val passes = swipeSetFor(pass, entries)
        val position = passes.indexOfFirst { it.id == passId }
        if (position < 0) return PassPages.Gone
        return PassPages.Showing(passes, position, isPassGroup = groupOf(pass, entries) != null)
    }

    /**
     * What [pass] could be grouped with: the other entries of its list, without its own pass group.
     * Empty with grouping switched off.
     */
    fun candidatesFor(pass: Pass): List<PassListEntry> {
        if (!isEnabled) return emptyList()
        val entries = entriesIn(listStateOf(pass))
        val ownGroup = groupOf(pass, entries)
        return entries.filter { entry ->
            when (entry) {
                is PassListEntry.Single -> entry.pass.id != pass.id
                is PassListEntry.Group -> entry != ownGroup
            }
        }
    }

    /** whether [pass] can join [target]: both in the same list, not yet in the same pass group, grouping switched on */
    fun canJoin(pass: Pass, target: Pass): Boolean = isEnabled &&
            pass.id != target.id &&
            listStateOf(pass) == listStateOf(target) &&
            (pass.grouping.group == null || pass.grouping != target.grouping)

    /**
     * Puts [pass] into the pass group of [target] - or starts a new pass group of both when [target] is in none.
     * Returns false, changing nothing, when they cannot be joined (see [canJoin]).
     */
    fun join(pass: Pass, target: Pass): Boolean {
        if (!canJoin(pass, target)) return false
        saveAll(PassGroupRules.join(pass, target))
        return true
    }

    /**
     * Takes the passes out of their pass groups for good: they are not grouped automatically again.
     * The returned [Undo] gives them back their previous membership.
     */
    fun ungroup(passes: Collection<Pass>): Undo {
        val previousGroupings = passes.associate { it.id to it.grouping }
        saveAll(PassGroupRules.ungroup(passes.toList()))

        return Undo {
            val restored = previousGroupings.mapNotNull { (id, grouping) ->
                passStore.getPass(id)?.also { it.grouping = grouping }
            }
            saveAll(restored)
        }
    }

    /**
     * Auto-grouping of freshly imported passes with matching passes of the active list (and with each other),
     * see [PassGroupRules.belongTogether]. Returns how many of the imported passes ended up in a pass group.
     */
    fun autoGroup(importedIds: Collection<String>): Int {
        if (!isEnabled) return 0

        val importedPasses = importedIds.distinct().mapNotNull { passStore.getPass(it) }
        val changed = PassGroupRules.autoGroup(importedPasses, passStore.archive.passesIn(ArchiveState.ACTIVE))
        saveAll(changed)
        return importedPasses.count { it in changed }
    }

    /**
     * An update replaced a pass: [updated] keeps the [previous] membership unless it brings its own Passbook group.
     */
    fun keepMembershipAfterUpdate(previous: PassGrouping, updated: Pass) {
        if (PassGroupRules.keepGroupingAfterUpdate(previous, updated)) {
            saveAll(listOf(updated))
        }
    }
}
