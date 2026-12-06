package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Placement
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/**
 * A fight going on: the [encounter] it is, the Initiative [order], whose turn it is ([index] in the order), the
 * [round], 1 and up, where everyone stood as it began, what the adventure planned for how it may end, the [loot] the
 * party finds if it wins, and the rounds begun since anyone last took damage ([calmRounds]).
 */
class Combat(
    val encounter: Encounter.Id,
    order: List<ActorId>,
    val index: Int,
    val round: Int,
    val placement: Placement,
    val options: Encounter.Options,
    val loot: DndEncounter.Loot?,
    val calmRounds: Int,
) {
    val order: List<ActorId> = order.toList()

    init {
        require(index in this.order.indices) { "Turn $index is not one of the ${this.order.size} in the order" }
        require(round >= 1) { "A fight's rounds count from 1, not $round" }
        require(calmRounds >= 0) { "Calm rounds can't be $calmRounds" }
    }

    /** Whose turn it is. */
    val current: ActorId get() = order[index]

    /** The turn at [index] of [round], every round begun since this one a calm one so far. */
    internal fun at(index: Int, round: Int) =
        Combat(encounter, order, index, round, placement, options, loot, calmRounds + round - this.round)

    /** The same fight with its calm broken. */
    internal fun hurt() = Combat(encounter, order, index, round, placement, options, loot, 0)

    override fun equals(other: Any?): Boolean = other is Combat && other.encounter == encounter &&
        other.order == order && other.index == index && other.round == round &&
        other.placement.grid == placement.grid && other.placement.positions == placement.positions &&
        other.options == options && other.loot == loot && other.calmRounds == calmRounds

    override fun hashCode(): Int = listOf(
        encounter, order, index, round, placement.grid, placement.positions, options, loot, calmRounds,
    ).hashCode()

    override fun toString(): String =
        "Combat(encounter=$encounter, order=$order, index=$index, round=$round, grid=${placement.grid}, " +
            "positions=${placement.positions}, options=$options, loot=$loot, calmRounds=$calmRounds)"
}
