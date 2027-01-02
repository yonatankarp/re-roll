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

    /**
     * The foes whose Opportunity Attacks [mover] provokes taking [walk], in the order they would strike: the one read
     * that judges a walk, each foe's Reaction, sight of the mover and the rest as the fight stands.
     */
    fun provokedBy(state: DndState, mover: Actor, walk: Walk): List<ActorId>

    /** The cover [target] has against what [from] aims at it. */
    fun coverAgainst(state: DndState, from: Actor, target: Actor): Cover

    /**
     * The squares of the map [caster]'s area of [spell] spans aimed at [square]; none out of a fight, for a caster with
     * no square, for a spell it doesn't know as an area it saves against, for a cube from it aimed at a square that is
     * not beside it, or for a cone or a line aimed at its own square.
     * A cone or a line is meant to be aimed within its length, as the picker offers it; farther off, only part is given.
     */
    fun areaSquares(state: DndState, caster: Actor, spell: Spell.Id, square: Square): Set<Square>

    /**
     * The longest reach, in feet, of [actor]'s melee attacks of the kind it makes Opportunity Attacks with (no spell, and
     * no bare Unarmed Strike while it keeps its Reaction for one); none with no such attack. Not whether it can make one
     * now, nor with which: only [provokedBy] judges a walk.
     */
    fun meleeReach(actor: Actor): Int?

    companion object {
        /** The reads of fights played by [rulebook]. */
        fun of(rulebook: Rulebook): FightReads = RulesFightReads(rulebook)
    }
}
