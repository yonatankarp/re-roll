package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.SaveEdge
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// What a creature is likely to deal: averages only, never the game's dice.

/**
 * The damage a round [actor] is likely to deal the other side with its best action, reckoned as [reckoning] says: of
 * each action it knows and can afford whatever it has left of its turn (a levelled spell only while it has a slot left
 * for it, and a spell only with its costly components, [hasMaterialFor]), its routine's average damage on each of the
 * first six foes still standing in the Initiative order, spread evenly over them, what a spell it can cast without an
 * attack roll is likely to deal them ([castDamage]), and so the spell of a Spell Scroll it can read ([scrollsToRead])
 * while nothing bars it from spells, or what a feature it has a use left of is ([featureDamage]). A foe deals the
 * party's share of it. None with no foe standing.
 */
internal fun DndState.threat(actor: Actor, rulebook: Rulebook, reckoning: Reckoning = Reckoning.Likely): Double {
    val combat = combat ?: return 0.0
    val foes = knownFoes(actor.side, rulebook).take(FOES_WEIGHED)
    if (foes.isEmpty()) return 0.0
    val known = actor.knownActions(rulebook)
    val best = known.filter { actor.canAfford(it, rulebook) && hasMaterialFor(actor, it, rulebook) && reckoning.counts(it) }.fold(0.0) { most, action ->
        val routine = actor.routineOf(action.id, rulebook).map { step -> known.single { it.id == step } }
        val each = foes.fold(0.0) { sum, foe ->
            sum + routine.fold(0.0) { total, step -> total + likelyDamage(actor, foe, step, rulebook, reckoning) }
        } / foes.size
        maxOf(most, each)
    }
    val bestCast = actor.spells(rulebook)
        .filter { actor.canCast(it) && hasMaterialFor(actor, it, rulebook) && !actor.handsTooFullFor(it, rulebook) && reckoning.counts(it) }.fold(best) { most, spell ->
            maxOf(most, castDamage(actor, spell, foes, rulebook, reckoning))
        }
    // A Spell Scroll it can read counts however the threat is reckoned, as reading it spends no slot.
    val barred = actor.barredFromSpells
    val readable = if (barred) emptyList() else actor.scrollsToRead(rulebook)
    val bestRead = readable.fold(bestCast) { most, (_, spell) -> maxOf(most, castDamage(actor, spell, foes, rulebook, reckoning)) }
    val bestUse = actor.build?.features.orEmpty().flatMap { it.activations }
        .filter { activation -> reckoning.counts(activation) && actor.canPayFor(activation, rulebook) }
        .fold(bestRead) { most, activation -> maxOf(most, featureDamage(actor, activation, foes, rulebook, reckoning)) }
    return if (actor.side == Actor.Side.Party) bestUse else bestUse * (combat.partyShare ?: difficulty.share).fraction
}

/**
 * The damage [user]'s way of using a feature is likely to deal [foes], spread evenly over them: for one that makes a foe
 * save against damage, what one foe likely takes of it, half on a success ([likelySaveDamage]). None for any other.
 */
private fun featureDamage(
    user: Actor,
    activation: Feature.Activation,
    foes: List<Actor>,
    rulebook: Rulebook,
    reckoning: Reckoning,
): Double = when (val effect = activation.effect) {
    is Feature.Activation.Effect.SaveDamage ->
        foes.sumOf { likelySaveDamage(user, it, effect.ability, effect.damage, SavedDamage.Half, rulebook, reckoning) } / foes.size
    is Feature.Activation.Effect.Heal, is Feature.Activation.Effect.SharedHeal, Feature.Activation.Effect.ExtraAction,
    Feature.Activation.Effect.SteadyAim, is Feature.Activation.Effect.Lasting, Feature.Activation.Effect.UnarmedStrike,
    is Feature.Activation.Effect.PoolHeal, is Feature.Activation.Effect.EndConditions, is Feature.Activation.Effect.Tactics,
    is Feature.Activation.Effect.Regain,
    -> 0.0
}

/**
 * The damage [caster]'s [spell] is likely to deal [foes] when cast without an attack roll, spread evenly over them: with
 * darts, a dart's damage on average as each foe takes it, times its darts as cast with a slot of its own level; with a
 * saving throw that deals damage, what one foe likely takes of it ([likelySaveDamage]), as cast with a slot of its own
 * level, times two for an area while two foes are left to catch. None for any other spell.
 */
private fun castDamage(caster: Actor, spell: Spell, foes: List<Actor>, rulebook: Rulebook, reckoning: Reckoning): Double =
    when (val resolves = spell.resolves) {
        is Spell.Resolution.Attack -> 0.0
        is Spell.Resolution.Save -> when (val failed = resolves.onFail) {
            is Spell.Resolution.Save.OnFail.Damages -> {
                val damage = caster.saveDamageOf(failed)
                val onSuccess = caster.savedDamageOf(spell)
                val caught = if (resolves.area != null) minOf(AREA_CATCHES, foes.size) else 1
                caught * foes.sumOf { likelySaveDamage(caster, it, resolves.ability, damage, onSuccess, rulebook, reckoning, spell.id) } / foes.size
            }
            is Spell.Resolution.Save.OnFail.Afflicts, is Spell.Resolution.Save.OnFail.Commanded, is Spell.Resolution.Save.OnFail.Modifies,
            is Spell.Resolution.Save.OnFail.Outlines,
            is Spell.Resolution.Save.OnFail.Picked,
            is Spell.Resolution.Save.OnFail.Polymorphs,
            -> 0.0
        }
        is Spell.Resolution.Automatic.Darts -> {
            val damage = resolves.damage
            val average = damage.amount.doubledAverage(caster.numbers(rulebook)) / 2.0
            val each = foes.sumOf { it.damageResponse(rulebook).takenOnAverage(average, damage.type) } / foes.size
            each * resolves.targets.count
        }
        is Spell.Resolution.Automatic.Gives -> 0.0
    }

/**
 * The [damage] [target] likely takes of [caster]'s, worked out from the caster, on a saving throw of [ability]: its
 * average as the target takes it, times the chance the save fails, a d20 plus the target's save bonus against the
 * caster's spell save DC (every time when the [reckoning] is sure), and what [onSuccess] leaves of it times the chance
 * the save succeeds.
 */
internal fun likelySaveDamage(
    caster: Actor,
    target: Actor,
    ability: Ability,
    damage: Damage,
    onSuccess: SavedDamage,
    rulebook: Rulebook,
    reckoning: Reckoning = Reckoning.Likely,
    spell: Spell.Id? = null,
): Double {
    val numbers = caster.numbers(rulebook)
    val saved = when (reckoning) {
        Reckoning.Sure -> 0.0
        Reckoning.Likely, Reckoning.Free -> target.saveChance(ability, caster.spellSaveDc(spell, rulebook), rulebook)
    }
    val dealt = target.damageResponse(rulebook).takenOnAverage(damage.amount.doubledAverage(numbers) / 2.0, damage.type)
    return (1 - saved) * dealt + saved * onSuccess.keptOnAverage(dealt)
}

/** The chance [this] creature's saving throw of [ability] reaches [dc]: a d20 plus its save bonus, kept to 0 to 1. */
internal fun Actor.saveChance(ability: Ability, dc: Int, rulebook: Rulebook): Double =
    d20Chance(saveBonus(ability, rulebook), dc)

/**
 * The chance [this] creature makes its save against a spell that [resolves] so at [dc]: with Advantage where the spell
 * says so, and with Disadvantage or no chance at all for a type of creature its edges name.
 */
internal fun Actor.spellSaveChance(resolves: Spell.Resolution.Save, dc: Int, rulebook: Rulebook): Double {
    val worse = resolves.edges.filter { creatureType(rulebook) in it.types }.map { it.roll }
    if (SaveEdge.Roll.Fails in worse) return 0.0
    return Edge.of(resolves.advantage, SaveEdge.Roll.Disadvantage in worse).chance(saveChance(resolves.ability, dc, rulebook))
}

/** The chance a d20 plus [bonus] reaches [dc], kept to 0 to 1. */
internal fun d20Chance(bonus: Int, dc: Int): Double = ((D20_PLUS_ONE + bonus - dc) / D20_FACES).coerceIn(0.0, 1.0)

/** The chance of a d20 roll with this edge going its way, where one d20 alone would go so with the chance [once]. */
internal fun Edge.chance(once: Double): Double = when (this) {
    Edge.None -> once
    Edge.Advantage -> 1 - (1 - once) * (1 - once)
    Edge.Disadvantage -> once * once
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
            KnownAction.Cost.ActionAndSpellSlot, KnownAction.Cost.ActionAndUse -> false
        }
    }

    /** Whether a way of using a feature counts toward the threat reckoned this way: not one spending a use when free. */
    fun counts(activation: Feature.Activation): Boolean = when (this) {
        Likely, Sure -> true
        Free -> activation.spends.isEmpty()
    }

    /** Whether [spell], which strikes without a roll, counts toward the threat reckoned this way: not with a slot when free. */
    fun counts(spell: Spell): Boolean = when (this) {
        Likely, Sure -> true
        Free -> spell.isCantrip
    }
}

/**
 * The damage [attacker]'s [action] is likely to deal [target]: the chance it hits, on a d20 with the likely edge (every
 * time when the [reckoning] is sure), times the average of each part of its damage as the target takes it, of the type
 * the caster would pick where a spell attack lets it, or the creature where its stat block prints `types`
 * ([typedAgainst]), with a twentieth more for Critical Hits, or every die twice over where every hit is one ([CertainCritical]); Savage
 * Attacker's first damage counts the higher of two rolls ([SavageDamage]), once a turn, so once in a routine, as a
 * character's repeats only a spell's beams. A stat block's extra dice on a roll with Advantage, and Sneak Attack's dice
 * where the hit would deal them, are added as they are, past the target's defences, and so is what the attacker's effects add
 * to its damage ([damageBonus]). Each favor on the attacker its hit carries, and each mark the attacker left on the
 * target, adds its average as the target takes it.
 */
internal fun DndState.likelyDamage(
    attacker: Actor,
    target: Actor,
    action: KnownAction,
    rulebook: Rulebook,
    reckoning: Reckoning = Reckoning.Likely,
): Double {
    val attack = action.attack
    val roll = EdgeRule.Roll(this, attacker, target, action, rulebook)
    val edge = EdgeRule.estimate(roll)
    val hit = when (reckoning) {
        Reckoning.Sure -> 1.0
        Reckoning.Likely, Reckoning.Free -> hitChance(attacker, target, action, rulebook)
    }
    // Every hit a Critical Hit, its dice rolled twice over; otherwise a twentieth more for the ones the d20 makes.
    val certain = CertainCritical.estimate(roll)
    val times = if (certain) CRITICAL else 1
    val weight = if (certain) 1.0 else CRITICAL_WEIGHT
    val numbers = attacker.numbers(rulebook)
    val response = damageResponseOf(target, rulebook)
    val savage = SavageDamage.strikes(attacker, action.id)
    val nonmagical = attacker.attacksNonmagically(action.id, rulebook)
    // Damage whose type its dealer picks (a spell attack's or a stat block's) is of the one the target takes the most from, as the hit does.
    val dealt = attacker.typedAgainst(action.id, target, attack.damage, rulebook).foldIndexed(0.0) { index, total, damage ->
        val average = if (savage && index == 0) {
            SavageDamage.estimate(damage.amount, numbers, times)
        } else {
            damage.amount.averageAt(numbers, times)
        }
        total + response.takenOnAverage(average, damage.type, nonmagical)
    }
    val extra = attacker.statBlockId?.let { rulebook.monster(it)?.advantageDamage }
        ?.takeIf { edge == Edge.Advantage }
        ?.let { it.average * times } ?: 0.0
    val sneak = sneakAttack(attacker, action.id, target, edge, rulebook)?.dice?.averageAt(numbers, times) ?: 0.0
    val bonus = attacker.damageBonus(action.id, rulebook)
    val riders = attacker.favorsOn(action.id).map { it.dice to it.type } + target.marksBy(attacker.id).map { it.dice to it.type }
    val ridden = riders.sumOf { (dice, type) -> response.takenOnAverage(dice.average * times, type) }
    return hit * ((dealt + ridden + extra + sneak + bonus) * weight)
}

/**
 * The chance [attacker]'s [action] hits [target]: on a d20 plus its bonus (2 less for each level of the attacker's
 * Exhaustion) against the target's Armor Class, at least one in twenty and at most nineteen, with the likely edge.
 */
internal fun DndState.hitChance(attacker: Actor, target: Actor, action: KnownAction, rulebook: Rulebook): Double {
    val bonus = attacker.attackBonus(action.attack)
    val need = target.armorClass(rulebook) - bonus
    val once = ((D20_PLUS_ONE - need) / D20_FACES).coerceIn(LEAST_CHANCE, MOST_CHANCE)
    return likelyEdge(attacker, target, action, rulebook).chance(once)
}

private const val FOES_WEIGHED = 6

private const val D20_PLUS_ONE = 21.0

private const val D20_FACES = 20.0

private const val LEAST_CHANCE = 0.05

private const val MOST_CHANCE = 0.95

private const val CRITICAL_WEIGHT = 1.05

private const val CRITICAL = 2

/** How many foes an area is reckoned to catch at most. */
private const val AREA_CATCHES = 2
