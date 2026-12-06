package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.grid.Placement
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/**
 * A fight going on: the [encounter] it is, the Initiative [order], whose turn it is ([index] in the order), the
 * [round], 1 and up, and where everyone stood as it began.
 */
class Combat(
    val encounter: Encounter.Id,
    order: List<ActorId>,
    val index: Int,
    val round: Int,
    val placement: Placement,
) {
    val order: List<ActorId> = order.toList()

    init {
        require(index in this.order.indices) { "Turn $index is not one of the ${this.order.size} in the order" }
        require(round >= 1) { "A fight's rounds count from 1, not $round" }
    }

    /** Whose turn it is. */
    val current: ActorId get() = order[index]

    internal fun at(index: Int, round: Int) = Combat(encounter, order, index, round, placement)

    override fun equals(other: Any?): Boolean = other is Combat && other.encounter == encounter &&
        other.order == order && other.index == index && other.round == round &&
        other.placement.grid == placement.grid && other.placement.positions == placement.positions

    override fun hashCode(): Int =
        listOf(encounter, order, index, round, placement.grid, placement.positions).hashCode()

    override fun toString(): String =
        "Combat(encounter=$encounter, order=$order, index=$index, round=$round, grid=${placement.grid}, " +
            "positions=${placement.positions})"
}
