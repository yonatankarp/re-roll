package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

// Weapons thrown in a fight land on the ground, and one can be picked up a turn, for free.

/**
 * What [this] creature can pick up: once a turn, each weapon lying within 5 feet of its square, in the order they
 * landed.
 */
internal fun Actor.pickingUp(state: DndState): List<TurnChoice> {
    val combat = state.combat ?: return emptyList()
    val square = combat.placement.positions[id] ?: return emptyList()
    if (DndEvent.ItemPickedUp.MARK in usedThisTurn) return emptyList()
    return combat.dropped.withIndex()
        .filter { (_, dropped) -> square.feetTo(dropped.at) <= WITHIN_REACH }
        .map { (place, dropped) -> TurnChoice.PickUp(place, dropped.item) }
}

/**
 * [thrower]'s [weapon], thrown at [target], landing on the target's square, else the thrower's, else the grid's first,
 * hit or miss; nothing is thrown that the thrower no longer has at hand, nor once the fight is over, which leaves the
 * weapon in hand, where the fight's end would have put it back.
 */
internal fun DndState.thrown(thrower: Actor, weapon: ContentId, target: ActorId): List<DndEvent> {
    val combat = combat ?: return emptyList()
    if (weapon !in thrower.atHand()) return emptyList()
    val positions = combat.placement.positions
    val at = positions[target] ?: positions[thrower.id] ?: Square(0, 0)
    return listOf(DndEvent.WeaponThrown(thrower.id, weapon, at))
}

private const val WITHIN_REACH = 5
