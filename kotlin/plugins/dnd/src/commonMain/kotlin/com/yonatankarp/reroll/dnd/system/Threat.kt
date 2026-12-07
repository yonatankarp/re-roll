package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// What a creature is likely to deal: averages only, never the game's dice.

/**
 * The damage a round [actor] is likely to deal the other side with its best action, reckoned as [reckoning] says: of
 * each action it knows and can afford whatever it has left of its turn (a levelled spell only while it has a slot left
 * for it), its routine's average damage on each of the first six foes still standing in the Initiative order, spread
 * evenly over them, or what a spell it can cast without an attack roll is likely to deal them ([castDamage]). A foe
 * deals the party's share of it. None with no foe standing.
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
        maxOf(most, castDamage(actor, spell, foes, rulebook, reckoning))
    }
    return if (actor.side == Actor.Side.Party) bestCast else bestCast * (combat.partyShare ?: difficulty.share).fraction
}

/**
 * The damage [caster]'s [spell] is likely to deal [foes] when cast without an attack roll, spread evenly over them: with
 * darts, a dart's damage on average as each foe takes it, times its darts as cast with a slot of its own level; with a
 * saving throw that deals damage, what one foe likely takes of it ([likelySaveDamage]). None for any other spell.
 */
private fun castDamage(caster: Actor, spell: Spell, foes: List<Actor>, rulebook: Rulebook, reckoning: Reckoning): Double =
    when (val resolves = spell.resolves) {
        is Spell.Resolution.Attack -> 0.0
        is Spell.Resolution.Save -> when (resolves.onFail) {
            is Spell.Resolution.Save.OnFail.Damages ->
                foes.sumOf { likelySaveDamage(caster, it, spell, resolves, rulebook, reckoning) } / foes.size
            is Spell.Resolution.Save.OnFail.Afflicts -> 0.0
        }
        is Spell.Resolution.Automatic -> {
            val damage = resolves.damage
            if (damage == null) {
                0.0
            } else {
                val average = damage.amount.doubledAverage(caster.numbers(rulebook)) / 2.0
                val each = foes.sumOf { it.damageResponse(rulebook).takenOnAverage(average, damage.type) } / foes.size
                each * resolves.targets.count
            }
        }
    }

/**
 * The damage [target] likely takes of [caster]'s [spell], saved against as [save] says: its average at the caster's
 * tier as the target takes it, times the chance the save fails, a d20 plus the target's save bonus against the caster's
 * spell save DC (every time when the [reckoning] is sure).
 */
internal fun likelySaveDamage(
    caster: Actor,
    target: Actor,
    spell: Spell,
    save: Spell.Resolution.Save,
    rulebook: Rulebook,
    reckoning: Reckoning = Reckoning.Likely,
): Double {
    val numbers = caster.numbers(rulebook)
    val saved = when (reckoning) {
        Reckoning.Sure -> 0.0
        Reckoning.Likely, Reckoning.Free ->
            target.saveChance(save.ability, numbers.spellSaveDc, rulebook)
    }
    val damage = spell.damageAt(CantripTier.at(checkNotNull(caster.build) { "${caster.id.value} casts no spell" }.level))
    val dealt = target.damageResponse(rulebook).takenOnAverage(damage.amount.doubledAverage(numbers) / 2.0, damage.type)
    return (1 - saved) * dealt
}

/** The chance [this] creature's saving throw of [ability] reaches [dc]: a d20 plus its save bonus, kept to 0 to 1. */
internal fun Actor.saveChance(ability: Ability, dc: Int, rulebook: Rulebook): Double =
    ((D20_PLUS_ONE + saveBonus(ability, rulebook) - dc) / D20_FACES).coerceIn(0.0, 1.0)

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
    val hit = when (reckoning) {
        Reckoning.Sure -> 1.0
        Reckoning.Likely, Reckoning.Free -> hitChance(attacker, target, action, rulebook)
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

/**
 * The chance [attacker]'s [action] hits [target]: on a d20 plus its bonus (2 less for each level of the attacker's
 * Exhaustion) against the target's Armor Class, at least one in twenty and at most nineteen, with the likely edge.
 */
internal fun DndState.hitChance(attacker: Actor, target: Actor, action: KnownAction, rulebook: Rulebook): Double {
    val bonus = action.attack.bonus - EXHAUSTION_PENALTY * attacker.exhaustion.levels
    val need = target.armorClass(rulebook) - bonus
    val once = ((D20_PLUS_ONE - need) / D20_FACES).coerceIn(LEAST_CHANCE, MOST_CHANCE)
    return when (likelyEdge(attacker, target, action.attack, rulebook)) {
        Edge.None -> once
        Edge.Advantage -> 1 - (1 - once) * (1 - once)
        Edge.Disadvantage -> once * once
    }
}

private const val FOES_WEIGHED = 6

private const val EXHAUSTION_PENALTY = 2

private const val D20_PLUS_ONE = 21.0

private const val D20_FACES = 20.0

private const val LEAST_CHANCE = 0.05

private const val MOST_CHANCE = 0.95

private const val CRITICAL_WEIGHT = 1.05
