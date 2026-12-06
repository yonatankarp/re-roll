package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Cover
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

/**
 * The attacks this creature can make on its turn: each action it knows that costs only the action it still has, at
 * each foe in the Initiative order still standing, within the action's reach or range, not behind Total Cover, and not
 * one that has it Charmed; action by action in the order known, foe by foe. A throw is not offered: the weapon would
 * land where it was thrown, which these rules don't play yet.
 */
internal fun Actor.attacks(state: DndState, rulebook: Rulebook): List<TurnChoice.Use> {
    if (!budget.action) return emptyList()
    val charmers = effects.filter { it.what == ActiveEffect.What.Has(Condition.Charmed) }.map { it.caster }.toSet()
    val foes = state.combat?.order.orEmpty().map(state.actors::getValue)
        .filter { it.side != side && !it.isDown && it.id !in charmers }
    return knownActions(rulebook)
        .filter { it.cost == KnownAction.Cost.Action && it.id !is KnownAction.Id.Thrown }
        .flatMap { action ->
            foes.filter {
                state.feetBetween(this, it) <= action.attack.range.feet && state.coverAgainst(this, it) != Cover.Total
            }.map { foe -> TurnChoice.Use(action.id, foe.id, foe.looks(rulebook)) }
        }
}

/** How [this] creature looks to whoever picks it as a target: a party member by its Hit Points, a foe by its wounds. */
private fun Actor.looks(rulebook: Rulebook): TurnChoice.Use.Looks = when (side) {
    Actor.Side.Party -> TurnChoice.Use.Looks.HitPoints(hp)
    Actor.Side.Enemy -> TurnChoice.Use.Looks.Hurt(Wounds.of(hp, statBlock(rulebook).stats().maxHp))
}
