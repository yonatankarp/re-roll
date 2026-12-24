package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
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

    /** A change for [minutes], that ends early when the user is Incapacitated when it lasts [untilIncapacitated]. */
    class Lasting(
        val change: Feature.Activation.Effect.Lasting.Change,
        val minutes: Int,
        val untilIncapacitated: Boolean = false,
    ) : Leaf

    data object EndConcentration : Leaf

    /** The one who rolled rolls the d20 again, the new roll standing, as Second Chance makes a foe. */
    data object Reroll : Leaf
}

/** An effect of an activation, by its `kind`; any other kind, and an effect with a piece not played, is told. */
internal val EFFECT: Reads<Leaf> = kinded(
    mapOf(
        "heal" to { heal() },
        "extraAction" to { Leaf.ExtraAction },
        "swapInitiative" to { Leaf.SwapInitiative },
        "modifier" to { modifier() },
        "endConcentration" to { Leaf.EndConcentration },
        "reroll" to { reroll() },
    ),
    KnownKinds.effects,
)

// Hit Points regained. Healing to half the target's own Hit Point maximum is told, and its amount, which it does not use
// and may leave empty, is left unchecked.
private fun Keys.heal(): Leaf? {
    val halfMax = tells { notPlayedWhenTrue("halfMax") }
    val amount = if (halfMax) null.also { notPlayed("amount") } else required("amount", AMOUNT)
    // Shared out among the creatures it reaches, each up to half its Hit Point maximum.
    val divided = optional("divided", Values.trueOrFalse) == true
    val half = optional("half", Values.trueOrFalse) == true
    notPlayed("creatureTypes", "pool")
    notPlayedWhenTrue("full", "perSlot")
    if (divided != half) tellWhole("heal")
    val effect = amount?.let { if (divided) Feature.Activation.Effect.SharedHeal(it) else Feature.Activation.Effect.Heal(it) }
    return effect?.let(Leaf::Heal)?.takeIf { allPlayed }
}

// The d20 rolled again as it was rolled; rolled again with Advantage or with neither edge, or giving Temporary Hit
// Points, is told.
private fun Keys.reroll(): Leaf? {
    notPlayedWhenTrue("advantage", "straight")
    notPlayed("tempHp")
    return Leaf.Reroll.takeIf { allPlayed }
}

private val UNTIL_TURN_ENDS = Lasts.Until("turnEnd")

// A modifier for whole minutes of a fight, ended early by the user's being Incapacitated when written so, or until this
// turn ends, its duration read as every duration is (LASTS). Any other duration is told at it, and a modifier with none
// told whole.
private fun Keys.modifier(): Leaf? {
    val lasts = optional("duration", LASTS)
    val untilIncapacitated = optional("untilIncapacitated", Values.trueOrFalse) == true
    val leaf = when (lasts) {
        is Lasts.Minutes, is Lasts.Concentration -> lasting(lasts, untilIncapacitated)
        Lasts.Instant, is Lasts.Until, Lasts.Described, null -> untilTurnEnds(lasts)
    }
    // Only a change that lasts minutes ends early this way; the activation tells it where nothing ends it so.
    if (untilIncapacitated && leaf !is Leaf.Lasting) tellAt("untilIncapacitated", "untilIncapacitated")
    notPlayed(*KnownKeys.modifierEffect.without("untilIncapacitated"))
    return leaf?.takeIf { allPlayed }
}

// A change for whole minutes of a fight; one held with Concentration, or for part of a minute, is told.
private fun Keys.lasting(lasts: Lasts, untilIncapacitated: Boolean): Leaf? {
    val minutes = when (lasts) {
        is Lasts.Minutes -> wholeMinutes(lasts.minutes) ?: tellDuration(lasts)
        Lasts.Instant, is Lasts.Concentration, is Lasts.Until, Lasts.Described -> tellDuration(lasts)
    }
    val change = required("modifier", LASTING_CHANGE)
    return if (minutes != null && change != null) Leaf.Lasting(change, minutes, untilIncapacitated) else null
}

// A modifier until this turn ends: Advantage on the next attack, or no moving. An instant or a longer one is told, and
// one with no duration told whole, so only one until this turn ends plays.
private fun Keys.untilTurnEnds(lasts: Lasts?): Leaf? {
    val leaf = required("modifier", TURN_MODIFIER)
    when {
        !has("duration") -> tellWhole("modifier")
        lasts != null && lasts != UNTIL_TURN_ENDS -> tellDuration(lasts)
    }
    return leaf
}

// Nothing, with the piece of a duration an effect does not play told: its Concentration, the moment it lasts until,
// minutes that are no whole minutes of a fight, its words, or the whole of an instant one.
private fun Keys.tellDuration(lasts: Lasts): Nothing? = when (lasts) {
    is Lasts.Concentration -> tellAt("duration.concentration", "concentration")
    is Lasts.Until -> tellAt("duration.until", lasts.moment)
    is Lasts.Minutes -> tellAt("duration.minutes", "minutes")
    Lasts.Described -> tellAt("duration.text", "text")
    Lasts.Instant -> tellAt("duration", "duration")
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
    notPlayed(*KnownKeys.advantage)
    notPlayedWhenTrue(*KnownKeys.advantageWhenTrue.without("once"))
    return Leaf.NextAttackAdvantage.takeIf { allPlayed }
}

private fun Keys.noMoving(): Leaf? {
    optional("speed", Values.oneOf(mapOf("none" to Unit), setOf("half", "double")))
    if (!has("speed")) tellWhole("actionLimit")
    notPlayedWhenTrue(*KnownKeys.actionLimitWhenTrue)
    notPlayed(*KnownKeys.actionLimit.without("speed"))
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

private val ADVANTAGE_ON = mapOf("checks" to Roll.Checks, "saves" to Roll.Saves, "attacks" to Roll.Attacks)

private enum class Roll { Checks, Saves, Attacks }

// Advantage on the checks or the saves of one ability, or on the attack rolls of spells.
private fun Keys.advantageWith(): Feature.Activation.Effect.Lasting.Change? {
    val on = required("on", Values.oneOf(ADVANTAGE_ON, setOf("attacksAgainst")))
    val ability = optional("ability", Values.oneOf(Words.abilities))
    val spellAttacks = optional("spellAttacks", Values.trueOrFalse) == true
    notPlayed(*KnownKeys.advantage.without("ability"))
    notPlayedWhenTrue(*KnownKeys.advantageWhenTrue.without("spellAttacks"))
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
    notPlayed(*KnownKeys.bonusModifier)
    notPlayedWhenTrue(*KnownKeys.bonusModifierWhenTrue)
    return if (to != null && bonus != null && allPlayed) Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus(bonus) else null
}

private fun Keys.noSpells(): Feature.Activation.Effect.Lasting.Change? {
    if (optional("noSpells", Values.trueOrFalse) != true) tellWhole("actionLimit")
    notPlayedWhenTrue(*KnownKeys.actionLimitWhenTrue.without("noSpells"))
    notPlayed(*KnownKeys.actionLimit)
    return Feature.Activation.Effect.Lasting.Change.NoSpells.takeIf { allPlayed }
}
