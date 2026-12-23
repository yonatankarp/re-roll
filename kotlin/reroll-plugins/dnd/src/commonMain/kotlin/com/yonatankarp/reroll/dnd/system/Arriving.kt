package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The monsters the fight keeps for the round that has just begun, after [round], coming into it fresh, each on its kept
 * square, or the open square nearest it when someone stands there, and last in the order, underwater holding its
 * breath from this round where it breathes only air; then the fight's share of
 * damage weighed again on the foes the party sees, kept only if lower. None while the round goes on.
 */
internal fun DndState.arrivingAsTheRoundBegins(round: Int, rulebook: Rulebook): List<DndEvent> {
    // shortcut: arrivals act last in their first round instead of rolling Initiative (weaker), until arrivals roll it.
    val combat = combat ?: return emptyList()
    if (combat.round <= round) return emptyList()
    val due = combat.plan.arrivals.filter { it.round <= combat.round }
    if (due.isEmpty()) return emptyList()
    val taken = combat.placement.positions.values.toMutableSet()
    val at = mutableMapOf<ActorId, Square>()
    for (arrival in due) {
        val square = arrival.at?.takeIf { it !in taken }
            ?: combat.placement.grid.nearestOpen(arrival.at ?: Square(0, 0), taken)
            ?: continue
        at[arrival.actor] = square
        taken += square
    }
    val monsters = due.map { arrival ->
        val statBlock = checkNotNull(rulebook.monster(arrival.monster)) { "No stat block for ${arrival.monster}" }
        val fresh = freshMonster(arrival.actor, arrival.monster, statBlock)
        if (combat.underwater) fresh.underwaterFrom(combat.round, rulebook) else fresh
    }
    val arrived = DndEvent.MonstersArrived(monsters, at)
    return listOfNotNull(arrived, reweighed(apply(arrived), rulebook))
}
