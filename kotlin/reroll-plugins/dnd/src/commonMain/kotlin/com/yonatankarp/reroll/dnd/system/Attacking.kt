package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

/**
 * The attacks this creature can make on its turn: each action it knows that it can afford with the action it still
 * has (and of one of limited use, a use left), at each foe in the Initiative order still standing, within the action's reach or range, not behind Total Cover,
 * and not one that has it Charmed; action by action in the order known, foe by foe. A levelled spell is offered at
 * every foe with the slot it would spend, then at every foe again with each higher slot left, when that adds to it.
 */
internal fun Actor.attacks(state: DndState, rulebook: Rulebook): List<TurnChoice.Use> {
    if (!budget.action) return emptyList()
    return knownActions(rulebook)
        .filter { canAfford(it, rulebook) }
        .flatMap { action ->
            val reached = foesInReach(action, state, rulebook)
            val upcasts = spellOf(action.id)?.let(::upcastSlots).orEmpty()
            (listOf(null) + upcasts).flatMap { slot ->
                reached.map { foe -> TurnChoice.Use(action.id, foe.id, foe.looks(rulebook), slot) }
            }
        }
}

/**
 * The foes [action] reaches from where this creature stands, in the Initiative order: still standing, within its reach
 * or range, not behind Total Cover, not one that has it Charmed, one its side knows of, not one it [spares], and one it
 * sees where the action is printed only at a creature it can see ([seesToAim]).
 */
internal fun Actor.foesInReach(action: KnownAction, state: DndState, rulebook: Rulebook): List<Actor> =
    state.foesOf(this, rulebook)
        .filter { reaches(action, it, state, rulebook) }
        .filterNot { spares(action.id, it, rulebook) }
        .filter { seesToAim(action.id, it, state, rulebook) }

/**
 * Whether [this] creature may aim [action] at [target] for what it sees: at any creature, but at one it sees itself
 * ([seesCreature]) where the action is a stat block's attack printed only at a creature it can see.
 */
internal fun Actor.seesToAim(action: KnownAction.Id, target: Actor, state: DndState, rulebook: Rulebook): Boolean {
    val printed = (action as? KnownAction.Id.Printed)?.let { place -> monster?.let { rulebook.monster(it) }?.action(place.index) }
    return printed?.seen != true || state.seesCreature(this, target, rulebook)
}

/**
 * Whether [action] reaches [target] from where this creature stands: within its reach or long range (underwater, a
 * weapon's normal range), not behind Total Cover.
 */
internal fun Actor.reaches(action: KnownAction, target: Actor, state: DndState, rulebook: Rulebook): Boolean =
    state.feetBetween(this, target) <= state.reachOf(this, action, rulebook) && state.coverAgainst(this, target) != Cover.Total

/** How [this] creature looks to whoever picks it as a target: a party member by its Hit Points, a foe by its wounds. */
internal fun Actor.looks(rulebook: Rulebook): TurnChoice.Use.Looks = when (side) {
    Actor.Side.Party -> TurnChoice.Use.Looks.HitPoints(hp)
    Actor.Side.Enemy -> TurnChoice.Use.Looks.Hurt(Wounds.of(hp, statBlock(rulebook).stats().maxHp))
}
