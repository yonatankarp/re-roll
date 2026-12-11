package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * One effect of an activation the rules play a part of: healing, healing shared out, one more action, Advantage on the
 * next attack this turn, no moving this turn, swapping Initiative with an ally, a change for some minutes of a fight, or
 * ending the user's Concentration. An activation plays the parts it is made of only together.
 */
internal sealed interface Leaf {
    class Heal(val effect: Feature.Activation.Effect) : Leaf

    data object ExtraAction : Leaf

    data object NextAttackAdvantage : Leaf

    data object NoMoving : Leaf

    data object SwapInitiative : Leaf

    class Lasting(val change: Feature.Activation.Effect.Lasting.Change, val minutes: Int) : Leaf

    data object EndConcentration : Leaf
}

/** An effect of an activation, by its `kind`; any other kind, and an effect with a piece not played, is told. */
internal val EFFECT: Reads<Leaf> = kinded(
    mapOf(
        "heal" to { heal() },
        "extraAction" to { Leaf.ExtraAction },
        "swapInitiative" to { Leaf.SwapInitiative },
        "modifier" to { modifier() },
        "endConcentration" to { Leaf.EndConcentration },
    ),
    KnownKinds.effects,
)

private fun Keys.heal(): Leaf? {
    val amount = required("amount", AMOUNT)
    // Shared out among the creatures it reaches, each up to half its Hit Point maximum.
    val divided = optional("divided", Values.trueOrFalse) == true
    val half = optional("half", Values.trueOrFalse) == true
    notPlayed("creatureTypes", "pool")
    notPlayedWhenTrue("full", "perSlot", "halfMax")
    if (divided != half) tellWhole("heal")
    val effect = amount?.let { if (divided) Feature.Activation.Effect.SharedHeal(it) else Feature.Activation.Effect.Heal(it) }
    return effect?.let(Leaf::Heal)?.takeIf { allPlayed }
}

private val TURN_END = mapOf("turnEnd" to Unit)

private val DURATION: Reads<Unit> = Keys.map {
    notPlayed("concentration", "minutes", "text")
    val until = optional("until", Values.oneOf(TURN_END, setOf("yourNextTurnStart", "yourNextTurnEnd", "itsNextTurnStart", "itsNextTurnEnd", "rest", "longRest")))
    if (!has("until")) tellWhole("duration")
    until?.takeIf { allPlayed }
}

// A modifier for some minutes of a fight, or until this turn ends.
private fun Keys.modifier(): Leaf? {
    val duration = written("duration")
    val forMinutes = duration is Yaml.Mapping && duration.entries.any { (key, _) -> key == "minutes" }
    return if (forMinutes) lasting() else untilTurnEnds()
}

// A change for whole minutes of a fight, with nothing else to its duration.
private fun Keys.lasting(): Leaf? {
    val minutes = required("duration", MINUTES)
    val change = required("modifier", LASTING_CHANGE)
    notPlayed(*MODIFIER_PIECES)
    return if (minutes != null && change != null && allPlayed) Leaf.Lasting(change, minutes) else null
}

private val MINUTES: Reads<Int> = Keys.map {
    val minutes = required("minutes", Values.whole(least = 1))
    notPlayed("concentration", "until", "text")
    minutes?.takeIf { allPlayed }
}

// The pieces of a modifier effect beside its modifier and duration, none played yet.
private val MODIFIER_PIECES = arrayOf(
    "option", "hpAtMost", "hpAbove", "endsOnDamage", "endsOn", "saveOnDamage", "endSave", "immuneWith", "gone",
    "repeatSave", "whileTempHp", "endsInLight", "untilIncapacitated", "casterIncapacitated", "studyEnds", "choose",
    "pick",
)

// A modifier until this turn ends: Advantage on the next attack, or no moving.
private fun Keys.untilTurnEnds(): Leaf? {
    val leaf = required("modifier", TURN_MODIFIER)
    // Only until this turn ends is played; an instant or a longer one is told.
    val lasts = when (written("duration")) {
        null -> tellWhole("modifier")
        is Yaml.Mapping -> required("duration", DURATION)
        is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null.also { notPlayed("duration") }
    }
    notPlayed(*MODIFIER_PIECES)
    return leaf?.takeIf { lasts != null && allPlayed }
}

private val TURN_MODIFIER: Reads<Leaf> = kinded(
    mapOf(
        "advantage" to { nextAttack() },
        "actionLimit" to { noMoving() },
    ),
    KnownKinds.modifiers,
)

private fun Keys.nextAttack(): Leaf? {
    required("on", Values.oneOf(mapOf("attacks" to Unit), setOf("saves", "checks", "attacksAgainst")))
    if (optional("once", Values.trueOrFalse) != true) tellWhole("advantage")
    notPlayed("ability", "conditions", "skills", "with")
    notPlayedWhenTrue("magical", "casterOnly", "spellAttacks", "halfMove")
    return Leaf.NextAttackAdvantage.takeIf { allPlayed }
}

private fun Keys.noMoving(): Leaf? {
    optional("speed", Values.oneOf(mapOf("none" to Unit), setOf("half", "double")))
    if (!has("speed")) tellWhole("actionLimit")
    notPlayedWhenTrue(
        "oneAction", "noActions", "noReactions", "noOpportunityAttacks", "noDisengage", "noDash", "oneAttack", "noSpells",
        "noAttacks", "dodgeOnly", "cantripsOnly", "oneThing",
    )
    notPlayed("spellFailure", "speedMax")
    return Leaf.NoMoving.takeIf { allPlayed }
}

/**
 * A modifier that lasts, as far as the rules play one: Resistance to a damage type, a bonus to the damage of weapon
 * attacks made with one ability, Advantage on the checks or saving throws of one ability or on spell attack rolls, a
 * bonus to the save DC of spells, or no spells.
 */
private val LASTING_CHANGE: Reads<Feature.Activation.Effect.Lasting.Change> = kinded(
    mapOf(
        "resistance" to { resistance() },
        "damageBonus" to { damageBonus() },
        "advantage" to { advantageWith() },
        "actionLimit" to { noSpells() },
        "bonus" to { bonusTo() },
    ),
    KnownKinds.modifiers,
)

private fun Keys.resistance(): Feature.Activation.Effect.Lasting.Change? =
    required("damage", Values.oneOf(Words.damageTypes))?.let(Feature.Activation.Effect.Lasting.Change::Resistance)

private fun Keys.damageBonus(): Feature.Activation.Effect.Lasting.Change? {
    val ability = optional("ability", Values.oneOf(Words.abilities))
    val bonus = required("amount", FLAT_AMOUNT)
    notPlayedWhenTrue("subtract", "once")
    // A bonus with any ability is not played yet.
    if (!has("ability")) tellWhole("damageBonus")
    return if (ability != null && bonus != null && allPlayed) Feature.Activation.Effect.Lasting.Change.DamageBonus(ability, bonus) else null
}

// An amount that adds a bonus and rolls no dice.
private val FLAT_AMOUNT: Reads<Formula> = Keys.map {
    val bonus = required("bonus", FORMULA)
    notPlayed("dice", "diceCount", "dieSize", "dieAtLeast", "reroll", "rerollOnes", "halfDice", "highest", "explode", "times")
    bonus?.takeIf { allPlayed }
}

private val ADVANTAGE_ON = mapOf("checks" to Roll.Checks, "saves" to Roll.Saves, "attacks" to Roll.Attacks)

private enum class Roll { Checks, Saves, Attacks }

// Advantage on the checks or the saves of one ability, or on the attack rolls of spells.
private fun Keys.advantageWith(): Feature.Activation.Effect.Lasting.Change? {
    val on = required("on", Values.oneOf(ADVANTAGE_ON, setOf("attacksAgainst")))
    val ability = optional("ability", Values.oneOf(Words.abilities))
    val spellAttacks = optional("spellAttacks", Values.trueOrFalse) == true
    notPlayed("conditions", "skills", "with")
    notPlayedWhenTrue("once", "magical", "casterOnly", "halfMove")
    when (on) {
        // Advantage on every check or save, or on spell attacks with one ability, is not played yet.
        Roll.Checks, Roll.Saves -> if (!has("ability") || spellAttacks) tellWhole("advantage")
        // Advantage on every attack, or on spell attacks with one ability, is not played yet.
        Roll.Attacks -> if (!spellAttacks || has("ability")) tellWhole("advantage")
        null -> Unit
    }
    if (on == null || !allPlayed) return null
    return when (on) {
        Roll.Checks -> ability?.let(Feature.Activation.Effect.Lasting.Change::AdvantageOnChecks)
        Roll.Saves -> ability?.let(Feature.Activation.Effect.Lasting.Change::AdvantageOnSaves)
        Roll.Attacks -> Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks
    }
}

// A bonus to the save DC of spells, and nothing else.
private fun Keys.bonusTo(): Feature.Activation.Effect.Lasting.Change? {
    val to = required("to", Values.oneOf(mapOf("spellDc" to Unit), setOf("ac", "attacks", "saves", "checks", "speed", "initiative", "maxHp", "attacksAgainst")))
    val bonus = required("amount", FLAT_AMOUNT)
    notPlayed("skill", "tool", "ability", "modes")
    notPlayedWhenTrue("once", "subtract", "melee", "ranged", "weapon")
    return if (to != null && bonus != null && allPlayed) Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus(bonus) else null
}

private fun Keys.noSpells(): Feature.Activation.Effect.Lasting.Change? {
    if (optional("noSpells", Values.trueOrFalse) != true) tellWhole("actionLimit")
    notPlayedWhenTrue(
        "oneAction", "noActions", "noReactions", "noOpportunityAttacks", "noDisengage", "noDash", "oneAttack", "noAttacks",
        "dodgeOnly", "cantripsOnly", "oneThing",
    )
    notPlayed("speed", "spellFailure", "speedMax")
    return Feature.Activation.Effect.Lasting.Change.NoSpells.takeIf { allPlayed }
}
