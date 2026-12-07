package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// What a creature is likely to deal: averages only, never the game's dice.

/**
 * The damage a round [actor] is likely to deal the other side with its best action, reckoned as [reckoning] says: of
 * each action it knows and can afford whatever it has left of its turn (a levelled spell only while it has a slot left
 * for it), its routine's average damage on each of the first six foes still standing in the Initiative order, spread
 * evenly over them, or what darts of a spell it can cast are likely to deal them. A foe deals the party's share of
 * it. None with no foe standing.
 */
internal fun DndState.threat(actor: Actor, rulebook: Rulebook, reckoning: Reckoning = Reckoning.Likely): Double {
    val combat = combat ?: return 0.0
    val knows = knownBy(actor.side, rulebook)
    val foes = combat.order.map(actors::getValue).filter { it.side != actor.side && !it.isDown && knows(it) }
        .take(FOES_WEIGHED)
    if (foes.isEmpty()) return 0.0
    val known = actor.knownActions(rulebook)
    val best = known.filter { actor.canAfford(it) && reckoning.counts(it) }.fold(0.0) { most, action ->
        val routine = actor.routineOf(action.id, rulebook).map { step -> known.single { it.id == step } }
        val each = foes.fold(0.0) { sum, foe ->
            sum + routine.fold(0.0) { total, step -> total + likelyDamage(actor, foe, step, rulebook, reckoning) }
        } / foes.size
        maxOf(most, each)
    }
    val bestCast = actor.spells(rulebook).filter { actor.canCast(it) && reckoning.counts(it) }.fold(best) { most, spell ->
        maxOf(most, castDamage(actor, spell, foes, rulebook))
    }
    return if (actor.side == Actor.Side.Party) bestCast else bestCast * (combat.partyShare ?: difficulty.share).fraction
}

/**
 * The damage [caster]'s [spell] is likely to deal [foes] when it strikes them with darts: a dart's damage on average as
 * each foe takes it, spread evenly over them, times its darts as cast with a slot of its own level. None for any other
 * spell.
 */
private fun castDamage(caster: Actor, spell: Spell, foes: List<Actor>, rulebook: Rulebook): Double {
    val automatic = when (val resolves = spell.resolves) {
        is Spell.Resolution.Automatic -> resolves
        is Spell.Resolution.Attack -> return 0.0
    }
    val damage = automatic.damage ?: return 0.0
    val average = damage.amount.doubledAverage(caster.numbers(rulebook)) / 2.0
    val each = foes.sumOf { it.damageResponse(rulebook).takenOnAverage(average, damage.type) } / foes.size
    return each * automatic.targets.count
}

/**
 * How a creature's threat is reckoned: [Likely] with every action it knows and the chance each hits, [Free] with only
 * what costs nothing it can run out of (weapons and cantrips, never a spell slot), [Sure] as if every attack hit.
 */
internal enum class Reckoning {
    Likely,
    Free,
    Sure,
    ;

    /** Whether [action] counts toward the threat reckoned this way. */
    fun counts(action: KnownAction): Boolean = when (this) {
        Likely, Sure -> true
        Free -> when (action.cost) {
            KnownAction.Cost.Action -> true
            KnownAction.Cost.ActionAndSpellSlot -> false
        }
    }

    /** Whether [spell], which strikes without a roll, counts toward the threat reckoned this way: not with a slot when free. */
    fun counts(spell: Spell): Boolean = when (this) {
        Likely, Sure -> true
        Free -> spell.isCantrip
    }
}

/**
 * The damage [attacker]'s [action] is likely to deal [target]: the chance it hits, on a d20 with the likely edge (every
 * time when the [reckoning] is sure), times the average of each part of its damage as the target takes it, with a
 * twentieth more for Critical Hits. A stat block's extra dice on a roll with Advantage, and Sneak Attack's dice where
 * the hit would deal them, are added as they are, past the target's defences.
 */
internal fun DndState.likelyDamage(
    attacker: Actor,
    target: Actor,
    action: KnownAction,
    rulebook: Rulebook,
    reckoning: Reckoning = Reckoning.Likely,
): Double {
    val attack = action.attack
    val edge = likelyEdge(attacker, target, attack, rulebook)
    val bonus = attack.bonus - EXHAUSTION_PENALTY * attacker.exhaustion.levels
    val need = target.armorClass(rulebook) - bonus
    val once = ((D20_PLUS_ONE - need) / D20_FACES).coerceIn(LEAST_CHANCE, MOST_CHANCE)
    val hit = when (reckoning) {
        Reckoning.Sure -> 1.0
        Reckoning.Likely, Reckoning.Free -> when (edge) {
            Edge.None -> once
            Edge.Advantage -> 1 - (1 - once) * (1 - once)
            Edge.Disadvantage -> once * once
        }
    }
    val numbers = attacker.numbers(rulebook)
    val response = target.damageResponse(rulebook)
    val dealt = attack.damage.fold(0.0) { total, damage ->
        total + response.takenOnAverage(damage.amount.doubledAverage(numbers) / 2.0, damage.type)
    }
    val extra = attacker.monster?.let { rulebook.monster(it)?.advantageDamage }
        ?.takeIf { edge == Edge.Advantage }
        ?.let { it.count * (it.die.sides + 1) / 2.0 } ?: 0.0
    val sneak = sneakAttack(attacker, action.id, target, edge, rulebook)?.dice?.doubledAverage(numbers)?.div(2.0) ?: 0.0
    return hit * ((dealt + extra + sneak) * CRITICAL_WEIGHT)
}

private const val FOES_WEIGHED = 6

private const val EXHAUSTION_PENALTY = 2

private const val D20_PLUS_ONE = 21.0

private const val D20_FACES = 20.0

private const val LEAST_CHANCE = 0.05

private const val MOST_CHANCE = 0.95

private const val CRITICAL_WEIGHT = 1.05
