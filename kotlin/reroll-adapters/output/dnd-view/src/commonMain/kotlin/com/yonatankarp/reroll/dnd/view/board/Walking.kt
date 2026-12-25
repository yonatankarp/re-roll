package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.FightReads
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.Offering
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.dnd.view.words.Names

/**
 * Walking in a fight as the rules read it ([reads]): the walks a creature can take now, each answered as the rules ask
 * where to, whether one gives a foe the party sees an Opportunity Attack, and the turn's movement, what is left of it
 * and the whole it started from, its Dashes counted.
 */
internal class Walking(private val reads: FightReads, private val names: Names) {
    /**
     * Each walk [mover] can take now by its default way, with the option that takes it when the rules ask where to, in
     * their order.
     */
    fun of(state: DndState, mover: Actor): List<Offering<Walk>> = walks(state, mover, shorter = false)

    /** The shorter way to each square [mover] can walk to now that has one, with the option that takes it. */
    fun shorter(state: DndState, mover: Actor): Map<Square, Offering<Walk>> =
        walks(state, mover, shorter = true).associateBy { it.what.reach.square }

    private fun walks(state: DndState, mover: Actor, shorter: Boolean): List<Offering<Walk>> =
        MoveTo(mover.id, reads.squaresToMove(state, mover)).offered.mapNotNull { offering ->
            when (val step = offering.what) {
                is MoveTo.Step.Walking -> if (step.shorter == shorter) Offering(step.walk, offering.option) else null
                MoveTo.Step.Stay -> null
            }
        }

    /** Whether taking [walk] gives a foe the party sees an Opportunity Attack against [mover]. */
    fun risky(state: DndState, mover: Actor, walk: Walk): Boolean = provokes(state, mover, walk) > 0

    /** How many foes the party sees taking [walk] gives an Opportunity Attack against [mover]. */
    fun provokes(state: DndState, mover: Actor, walk: Walk): Int =
        reads.provokedBy(state, mover, walk).count { !names.unseen(it, state) }

    /** The feet [mover] has left to move this turn. */
    fun left(state: DndState, mover: Actor): Int = reads.feetLeft(state, mover)

    /** The whole of [mover]'s movement this turn: what is left and what it has moved. */
    fun whole(state: DndState, mover: Actor): Int = left(state, mover) + (state.combat?.moved(mover.id) ?: 0)
}

/** [count] Opportunity Attacks, as "an Opportunity Attack" or "2 Opportunity Attacks". */
internal fun opportunityAttacks(count: Int): String = if (count == 1) "an Opportunity Attack" else "$count Opportunity Attacks"
