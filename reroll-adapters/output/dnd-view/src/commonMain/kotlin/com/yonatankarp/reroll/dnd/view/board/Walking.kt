package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.FightReads
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.Offering
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.kernel.actor.ActorId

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
    fun provokes(state: DndState, mover: Actor, walk: Walk): Int = provokers(state, mover, walk).size

    /**
     * The words warning that taking [walk] gives the foes the party sees an Opportunity Attack against [mover], naming
     * them, such as "Leaving the reach of Goblin Warrior: it may strike you"; none where it gives none.
     */
    fun warning(state: DndState, mover: Actor, walk: Walk): String? {
        val foes = provokers(state, mover, walk).map { names.of(it, state) }
        return when (foes.size) {
            0 -> null
            1 -> "Leaving the reach of ${foes.single()}: it may strike you"
            else -> "Leaving the reach of ${foes.dropLast(1).joinToString(", ")} and ${foes.last()}: they may strike you"
        }
    }

    private fun provokers(state: DndState, mover: Actor, walk: Walk): List<ActorId> =
        reads.provokedBy(state, mover, walk).filterNot { names.unseen(it, state) }

    /** The feet [mover] has left to move this turn. */
    fun left(state: DndState, mover: Actor): Int = reads.feetLeft(state, mover)

    /** The whole of [mover]'s movement this turn: what is left and what it has moved. */
    fun whole(state: DndState, mover: Actor): Int = left(state, mover) + (state.combat?.moved(mover.id) ?: 0)
}
