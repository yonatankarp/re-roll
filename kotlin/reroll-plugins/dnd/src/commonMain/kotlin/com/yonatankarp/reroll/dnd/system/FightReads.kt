package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * What a battle board reads of a fight in play, each answered by the very rule the fight is played by, so the board
 * never shows what the rules would not do. Built only by [of].
 */
interface FightReads {
    /** The squares the party sees right now, fog or none. */
    fun seenNow(state: DndState): Set<Square>

    /** The feet [actor] can still move this turn, its Dashes counted. */
    fun feetLeft(state: DndState, actor: Actor): Int

    /** Every square [actor] can still move to this turn, each at its cheapest, with the way there. */
    fun squaresToMove(state: DndState, actor: Actor): List<Walk>

    /** The foes whose Opportunity Attacks [mover] provokes taking [walk], in the order they would strike. */
    fun provokedBy(state: DndState, mover: Actor, walk: Walk): List<ActorId>

    /** The cover [target] has against what [from] aims at it. */
    fun coverAgainst(state: DndState, from: Actor, target: Actor): Cover

    /** The squares of the map [caster]'s area of [spell] spans aimed at [square]. */
    fun areaSquares(state: DndState, caster: Actor, spell: Spell.Id, square: Square): Set<Square>

    /** How far, in feet, [actor]'s melee attacks reach as it would make an Opportunity Attack; none with no such attack. */
    fun meleeReach(actor: Actor): Int?

    companion object {
        /** The reads of fights played by [rulebook]. */
        fun of(rulebook: Rulebook): FightReads = RulesFightReads(rulebook)
    }
}
