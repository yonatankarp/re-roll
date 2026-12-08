package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

/**
 * The attacks this creature can make on its turn: each action it knows that it can afford with the action it still
 * has, at each foe in the Initiative order still standing, within the action's reach or range, not behind Total Cover,
 * and not one that has it Charmed; action by action in the order known, foe by foe. A levelled spell is offered at
 * every foe with the slot it would spend, then at every foe again with each higher slot left, when that adds to it.
 */
internal fun Actor.attacks(state: DndState, rulebook: Rulebook): List<TurnChoice.Use> {
    if (!budget.action) return emptyList()
    return knownActions(rulebook)
        .filter(::canAfford)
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
 * or range, not behind Total Cover, not one that has it Charmed, and one its side knows of.
 */
internal fun Actor.foesInReach(action: KnownAction, state: DndState, rulebook: Rulebook): List<Actor> {
    val charmers = effects.filter { it.what == ActiveEffect.What.Has(Condition.Charmed) }.map { it.caster }.toSet()
    val known = state.knownBy(side, rulebook)
    return state.combat?.order.orEmpty().map(state.actors::getValue)
        .filter { it.side != side && !it.isDown && it.id !in charmers && known(it) }
        .filter { state.feetBetween(this, it) <= action.attack.range.feet && state.coverAgainst(this, it) != Cover.Total }
}

/** How [this] creature looks to whoever picks it as a target: a party member by its Hit Points, a foe by its wounds. */
internal fun Actor.looks(rulebook: Rulebook): TurnChoice.Use.Looks = when (side) {
    Actor.Side.Party -> TurnChoice.Use.Looks.HitPoints(hp)
    Actor.Side.Enemy -> TurnChoice.Use.Looks.Hurt(Wounds.of(hp, statBlock(rulebook).stats().maxHp))
}
