package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The monsters the fight keeps for the round that has just begun, after [round], coming into it ([arriving]). None while
 * the round goes on.
 */
internal fun DndState.arrivingAsTheRoundBegins(round: Int, rulebook: Rulebook): List<DndEvent> {
    val combat = combat ?: return emptyList()
    if (combat.round <= round) return emptyList()
    return arriving(combat.plan.arrivals.filter { (it.arrives as? Arrives.Round)?.round?.let { due -> due <= combat.round } == true }, rulebook)
}

/**
 * The monsters the fight keeps until a creature of a monster is Bloodied coming into it ([arriving]), once any creature
 * of that monster in the fight is at half its Hit Point maximum or fewer, down ones too.
 */
internal fun DndState.arrivingOnceBloodied(rulebook: Rulebook): List<DndEvent> {
    val combat = combat ?: return emptyList()
    val bloodied = actors.values.filter { it.hp * 2 <= it.maxHp(rulebook) }.mapNotNull { it.monster?.content }.toSet()
    return arriving(combat.plan.arrivals.filter { (it.arrives as? Arrives.Bloodied)?.monster in bloodied }, rulebook)
}

/**
 * The [due] monsters coming into the fight fresh, or as the party left them, each on its kept square, or the open
 * square nearest it when someone stands there, and last in the order, underwater holding its breath from this round
 * where it breathes only air; then the fight's share of damage weighed again on the foes the party sees, kept only if
 * lower.
 */
private fun DndState.arriving(due: List<FightPlan.Arrival>, rulebook: Rulebook): List<DndEvent> {
    // shortcut: arrivals act last in the round they come in instead of rolling Initiative (weaker), until arrivals roll it.
    val combat = combat ?: return emptyList()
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
    // One that had arrived before the party last ran from the fight comes in again as the party left it.
    val retreat = retreats[combat.encounter]
    val monsters = due.map { arrival ->
        val statBlock = checkNotNull(rulebook.monster(arrival.monster)) { "No stat block for ${arrival.monster}" }
        val fresh = freshMonster(arrival.actor, arrival.monster, statBlock)
        val arriving = retreat?.standing?.get(arrival.actor)?.let { fresh.asLeft(it, rulebook) } ?: fresh
        if (combat.underwater) arriving.underwaterFrom(combat.round, rulebook) else arriving
    }
    val arrived = DndEvent.MonstersArrived(monsters, at)
    return listOfNotNull(arrived, reweighed(apply(arrived), rulebook))
}
