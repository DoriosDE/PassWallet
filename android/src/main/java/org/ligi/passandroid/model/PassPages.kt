package org.ligi.passandroid.model

import org.ligi.passandroid.model.pass.Pass

/**
 * What the pass view shows while looking at a pass - see [PassGroups.pagesFor].
 */
sealed class PassPages {

    /** the pass is gone (deleted): the view closes */
    object Gone : PassPages()

    /** "pass [number] of [count]" while swiping through a pass group */
    data class GroupPosition(val number: Int, val count: Int)

    /**
     * Swiping through [passes] (never empty), looking at the one at [position].
     *
     * @param isPassGroup whether [passes] are the members of a pass group
     */
    data class Showing(val passes: List<Pass>, val position: Int, private val isPassGroup: Boolean) : PassPages() {

        val current: Pass get() = passes[position]

        /** where [current] is within its pass group - null when not swiping through a pass group */
        val groupPosition: GroupPosition?
            get() = if (isPassGroup) GroupPosition(number = position + 1, count = passes.size) else null

        /** after swiping to [newPosition] - positions outside the pages change nothing */
        fun at(newPosition: Int): Showing = if (newPosition in passes.indices) copy(position = newPosition) else this
    }
}
