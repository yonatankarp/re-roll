package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// What a creature is likely to deal: averages only, never the game's dice.

/**
 * The damage a round [actor] is likely to deal the other side with its best action: of each action it knows and can
 * afford whatever it has left of its turn (a levelled spell only while it has a slot left for it), its
 * routine's average damage on each of the first six foes still standing in the Initiative order, spread evenly over
 * them. A foe deals the party's share of it. None with no foe standing.
 */
internal fun DndState.threat(actor: Actor, rulebook: Rulebook): Double {
    val combat = combat ?: return 0.0
    val foes = combat.order.map(actors::getValue).filter { it.side != actor.side && !it.isDown }.take(FOES_WEIGHED)
    if (foes.isEmpty()) return 0.0
    val known = actor.knownActions(rulebook)
    val best = known.filter(actor::canAfford).fold(0.0) { most, action ->
        val routine = actor.routineOf(action.id, rulebook).map { step -> known.single { it.id == step } }
        val each = foes.fold(0.0) { sum, foe ->
            sum + routine.fold(0.0) { total, step -> total + likelyDamage(actor, foe, step, rulebook) }
        } / foes.size
        maxOf(most, each)
    }
    return if (actor.side == Actor.Side.Party) best else best * (combat.partyShare ?: difficulty.share).fraction
}

/**
 * The damage [attacker]'s [action] is likely to deal [target]: the chance it hits, on a d20 with the likely edge, times
 * the average of each part of its damage as the target takes it, with a twentieth more for Critical Hits. A stat
 * block's extra dice on a roll with Advantage are added as they are, past the target's defences.
 */
private fun DndState.likelyDamage(attacker: Actor, target: Actor, action: KnownAction, rulebook: Rulebook): Double {
    val attack = action.attack
    val edge = likelyEdge(attacker, target, attack, rulebook)
    val bonus = attack.bonus - EXHAUSTION_PENALTY * attacker.exhaustion.levels
    val need = target.armorClass(rulebook) - bonus
    val once = ((D20_PLUS_ONE - need) / D20_FACES).coerceIn(LEAST_CHANCE, MOST_CHANCE)
    val hit = when (edge) {
        Edge.None -> once
        Edge.Advantage -> 1 - (1 - once) * (1 - once)
        Edge.Disadvantage -> once * once
    }
    val numbers = attacker.numbers(rulebook)
    val response = target.damageResponse(rulebook)
    val dealt = attack.damage.fold(0.0) { total, damage ->
        total + response.takenOnAverage(damage.amount.doubledAverage(numbers) / 2.0, damage.type)
    }
    val extra = attacker.monster?.let { rulebook.monster(it)?.advantageDamage }
        ?.takeIf { edge == Edge.Advantage }
        ?.let { it.count * (it.die.sides + 1) / 2.0 } ?: 0.0
    return hit * ((dealt + extra) * CRITICAL_WEIGHT)
}

private const val FOES_WEIGHED = 6

private const val EXHAUSTION_PENALTY = 2

private const val D20_PLUS_ONE = 21.0

private const val D20_FACES = 20.0

private const val LEAST_CHANCE = 0.05

private const val MOST_CHANCE = 0.95

private const val CRITICAL_WEIGHT = 1.05
