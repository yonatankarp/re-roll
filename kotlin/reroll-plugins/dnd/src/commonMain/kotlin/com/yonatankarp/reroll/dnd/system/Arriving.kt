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
 * The monsters the fight keeps for an Initiative count coming into it ([arriving]) as the turn passes, those of the higher
 * count first: in their round, ahead of the next to take a turn when that one rolled below their count, which is the
 * first to when the count is above everyone's, or last as the turn would pass out of their round with none of those
 * having taken one. Those due last come in before those due ahead in the next round, which come in as their turn passes.
 */
internal fun DndState.arrivingAtTheCount(rulebook: Rulebook): List<DndEvent> {
    val combat = combat ?: return emptyList()
    val next = apply(DndEvent.TurnAdvanced).combat ?: return emptyList()
    val ahead = combat.plan.arrivals.filter { arrival ->
        (arrival.arrives as? Arrives.Count)?.round == next.round && next.current in arrival.behind
    }
    val last = combat.plan.arrivals.filter { arrival ->
        (arrival.arrives as? Arrives.Count)?.round?.let { due -> due == combat.round && next.round > due } == true
    }
    // Those due last in the round ending come in first: theirs is the turn it passes to, and those due ahead in the next
    // round come in as that turn passes on, so none is passed over for good.
    val (due, aheadOf) = if (last.isNotEmpty()) last to null else ahead to next.current
    return arriving(due.sortedByDescending { (it.arrives as? Arrives.Count)?.count }, rulebook, aheadOf)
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
 * square nearest it when someone stands there, and in the order just ahead of [aheadOf], or last, underwater holding
 * its breath from this round where it breathes only air; then the fight's share of damage weighed again on the foes
 * the party sees, kept only if lower.
 */
private fun DndState.arriving(due: List<FightPlan.Arrival>, rulebook: Rulebook, aheadOf: ActorId? = null): List<DndEvent> {
    // shortcut: arrivals act last in the round they come in, or on the count they come in at, instead of rolling
    // Initiative (weaker), until arrivals roll it.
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
    val arrived = DndEvent.MonstersArrived(monsters, at, aheadOf)
    return listOfNotNull(arrived, reweighed(apply(arrived), rulebook))
}
