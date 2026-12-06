package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Placement
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.Terrain
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/**
 * A fight going on: the [encounter] it is, the Initiative [order], whose turn it is ([index] in the order), the
 * [round], 1 and up, where everyone stands ([placement]), the ground it is fought on, what the adventure planned for
 * how it may end, the [loot] the party finds if it wins, the rounds begun since anyone last took damage
 * ([calmRounds]), the feet each creature has moved this turn of its own, and the share of damage the party takes in
 * this fight, weighed as it began ([partyShare]; null for the difficulty's own).
 */
class Combat(
    val encounter: Encounter.Id,
    order: List<ActorId>,
    val index: Int,
    val round: Int,
    val placement: Placement,
    val terrain: Terrain,
    val options: Encounter.Options,
    val loot: DndEncounter.Loot?,
    val calmRounds: Int,
    moved: Map<ActorId, Int>,
    val partyShare: PartyShare?,
) {
    val order: List<ActorId> = order.toList()

    /** Feet moved, by creature: one not listed has moved none. */
    private val moved: Map<ActorId, Int> = moved.filterValues { it != 0 }

    init {
        require(index in this.order.indices) { "Turn $index is not one of the ${this.order.size} in the order" }
        require(round >= 1) { "A fight's rounds count from 1, not $round" }
        require(calmRounds >= 0) { "Calm rounds can't be $calmRounds" }
        require(this.moved.values.all { it > 0 }) { "A creature can't have moved less than no feet" }
    }

    /** The feet [actor] has moved this turn of its own. */
    fun moved(actor: ActorId): Int = moved[actor] ?: 0

    /** Whose turn it is. */
    val current: ActorId get() = order[index]

    /**
     * The turn at [index] of [round], every round begun since this one a calm one so far, and the one whose turn it
     * now is yet to move.
     */
    internal fun at(index: Int, round: Int) = Combat(
        encounter, order, index, round, placement, terrain, options, loot, calmRounds + round - this.round,
        moved - order[index], partyShare,
    )

    /** The same fight with its calm broken. */
    internal fun hurt() =
        Combat(encounter, order, index, round, placement, terrain, options, loot, 0, moved, partyShare)

    /** The same fight with [actor] on [square], having moved [feet] more this turn. */
    internal fun movedTo(actor: ActorId, square: Square, feet: Int) = Combat(
        encounter, order, index, round, Placement(placement.grid, placement.positions + (actor to square)), terrain,
        options, loot, calmRounds, moved + (actor to moved(actor) + feet), partyShare,
    )

    override fun equals(other: Any?): Boolean = other is Combat && other.encounter == encounter &&
        other.order == order && other.index == index && other.round == round &&
        other.placement.grid == placement.grid && other.placement.positions == placement.positions &&
        other.terrain == terrain && other.options == options && other.loot == loot &&
        other.calmRounds == calmRounds && other.moved == moved && other.partyShare == partyShare

    override fun hashCode(): Int = listOf(
        encounter, order, index, round, placement.grid, placement.positions, terrain, options, loot, calmRounds, moved,
        partyShare,
    ).hashCode()

    override fun toString(): String =
        "Combat(encounter=$encounter, order=$order, index=$index, round=$round, grid=${placement.grid}, " +
            "positions=${placement.positions}, terrain=$terrain, options=$options, loot=$loot, " +
            "calmRounds=$calmRounds, moved=$moved, partyShare=$partyShare)"
}
