package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * One effect of an activation the rules play a part of: healing, healing shared out or drawn from a pool, one more
 * action, Advantage on the next attack this turn, no moving this turn, swapping Initiative with an ally, a change for
 * some minutes of a fight, ending the user's Concentration, ending a condition, a Dash, Disengage or Dodge, or getting
 * back a spell slot or a use. An activation plays the parts it is made of only together.
 */
internal sealed interface Leaf {
    class Heal(val effect: Feature.Activation.Effect) : Leaf

    class TempHp(val amount: Amount) : Leaf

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

    /** A change from the user's attack roll until its next turn starts. */
    class UntilNextTurn(val change: Feature.Activation.Effect.Lasting.Change.UntilNextTurn) : Leaf

    data object EndConcentration : Leaf

    /** The one who rolled rolls the d20 again, the new roll standing, as Second Chance makes a foe. */
    data object Reroll : Leaf

    /** The [condition] ends on the creature it reaches, as Lay On Hands ends Poisoned. */
    data class EndCondition(val condition: Condition) : Leaf

    /** The user takes [tactic], as Step of the Wind's Dash. */
    data class Takes(val tactic: Tactic) : Leaf

    /** The user gets back one of what [regained] names, as Wild Resurgence's level 1 spell slot. */
    data class Regain(val regained: Feature.Activation.Effect.Regain.Regained) : Leaf
}

/** An effect of an activation, by its `kind`; any other kind, and an effect with a piece not played, is told. */
internal val EFFECT: Reads<Leaf> = kinded(
    mapOf(
        "heal" to { heal() },
        "tempHp" to { tempHp() },
        "extraAction" to { Leaf.ExtraAction },
        "swapInitiative" to { Leaf.SwapInitiative },
        "modifier" to { modifier() },
        "endConcentration" to { Leaf.EndConcentration },
        "reroll" to { reroll() },
        "removeCondition" to { endCondition() },
        "dash" to { dash() },
        "disengage" to { Leaf.Takes(Tactic.Disengage) },
        "dodge" to { Leaf.Takes(Tactic.Dodge) },
        "regain" to { regain() },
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
    // Healing drawn from a pool, as Lay On Hands', heals all the room the target has up to what the pool holds, so its
    // amount is read and goes unused.
    val pool = optional("pool", HEALING_POOL)
    notPlayed("creatureTypes")
    notPlayedWhenTrue("full", "perSlot")
    // A pool of dice, as Healing Light's, heals by what is rolled, not point for point: told.
    val dicePool = pool != null && (written("amount") as? Yaml.Mapping)?.get("dice") != null
    if (divided != half || (pool != null && divided) || dicePool) tellWhole("heal")
    val effect = when {
        pool != null -> Feature.Activation.Effect.PoolHeal(pool)
        else -> amount?.let { if (divided) Feature.Activation.Effect.SharedHeal(it) else Feature.Activation.Effect.Heal(it) }
    }
    return effect?.let(Leaf::Heal)?.takeIf { allPlayed }
}

// Temporary Hit Points gained, rolled. A flat number of them is told whole: the features that give one cast a spell, which
// what stops a spell would stop, or give them with something else. Those shared out, or an amount written bare, are
// told at what says so.
private fun Keys.tempHp(): Leaf? {
    notPlayedWhenTrue("divided")
    if (has("amount") && written("amount") !is Yaml.Mapping) return null.also { notPlayed("amount") }
    val amount = required("amount", AMOUNT)
    if ((written("amount") as? Yaml.Mapping)?.get("dice") == null) tellWhole("tempHp")
    return amount?.let(Leaf::TempHp)?.takeIf { allPlayed }
}

// The pool a heal draws on, by the resource it names; a most spent at once, or Temporary Hit Points given, is told.
private val HEALING_POOL: Reads<Pool> = Keys.map {
    notPlayed("most", "temp")
    required("resource", POOL)
}

// A condition ended; one the user picks among several (`option`) is told.
private fun Keys.endCondition(): Leaf? {
    val condition = required("condition", Values.oneOf(Words.conditions))
    notPlayed("option")
    return condition?.let(Leaf::EndCondition)?.takeIf { allPlayed }
}

// A Dash; one for half the speed or one that provokes no Opportunity Attacks is told.
private fun Keys.dash(): Leaf? {
    notPlayedWhenTrue("half", "safe")
    return Leaf.Takes(Tactic.Dash).takeIf { allPlayed }
}

// One spell slot of a level (`slot:2`) or one use of a pool got back. All the slots (`slots`), more than one, a slot up
// to a level and one for each slot spent are told.
private fun Keys.regain(): Leaf? {
    val resource = required("resource", Values.text)
    val one = written("count").let { it == null || (it as? Yaml.Number)?.value == 1.0 }
    optional("count", ANYTHING)
    if (!one) tellAt("count", "count")
    notPlayed("maxLevel", "perSlot")
    val regained = resource?.let { regainedOf(it) ?: tellAt("resource", it) }
    return regained?.let(Leaf::Regain)?.takeIf { allPlayed }
}

private const val SLOT = "slot:"

// What a resource's name gives back: a spell slot of its level, or a use of the pool it names; null for all the slots.
private fun regainedOf(resource: String): Feature.Activation.Effect.Regain.Regained? = when {
    resource.startsWith(SLOT) -> resource.removePrefix(SLOT).toIntOrNull()?.takeIf { it in 1..HIGHEST_SLOT }
        ?.let(Feature.Activation.Effect.Regain.Regained::Slot)
    resource == "slots" -> null
    else -> Pool.parse(resource)?.let(Feature.Activation.Effect.Regain.Regained::Use)
}

private const val HIGHEST_SLOT = 9

// The d20 rolled again as it was rolled; rolled again with Advantage or with neither edge, or giving Temporary Hit
// Points, is told.
private fun Keys.reroll(): Leaf? {
    notPlayedWhenTrue("advantage", "straight")
    notPlayed("tempHp")
    return Leaf.Reroll.takeIf { allPlayed }
}

private val UNTIL_TURN_ENDS = Lasts.Until("turnEnd")

private val UNTIL_NEXT_TURN = Lasts.Until("yourNextTurnStart")

// A modifier for whole minutes of a fight, ended early by the user's being Incapacitated when written so, or until this
// turn ends, its duration read as every duration is (LASTS). Any other duration is told at it, and a modifier with none
// told whole.
private fun Keys.modifier(): Leaf? {
    val lasts = optional("duration", LASTS)
    val untilIncapacitated = optional("untilIncapacitated", Values.trueOrFalse) == true
    val leaf = when (lasts) {
        is Lasts.Minutes, is Lasts.Concentration -> lasting(lasts, untilIncapacitated)
        is Lasts.Until -> if (lasts == UNTIL_NEXT_TURN && written("modifier").isOnAttackRollsAlone()) untilNextTurn() else untilTurnEnds(lasts)
        Lasts.Instant, Lasts.Described, null -> untilTurnEnds(lasts)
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

// Whether a modifier is Advantage on attack rolls made with one ability, or on every attack roll against the one using it,
// and nothing else, as Reckless Attack's two are.
private fun Yaml?.isOnAttackRollsAlone(): Boolean {
    val modifier = this as? Yaml.Mapping ?: return false
    if (modifier["kind"] != Yaml.Text("advantage")) return false
    return when (modifier.entries.map { it.first }.toSet()) {
        setOf("kind", "on", "ability") -> modifier["on"] == Yaml.Text("attacks")
        setOf("kind", "on") -> modifier["on"] == Yaml.Text("attacksAgainst")
        else -> false
    }
}

// Advantage on attack rolls made with one ability, or on those against the one using it, until its next turn starts.
private fun Keys.untilNextTurn(): Leaf? = required("modifier", ON_ATTACK_ROLLS)?.let(Leaf::UntilNextTurn)

private val ON_ATTACK_ROLLS: Reads<Feature.Activation.Effect.Lasting.Change.UntilNextTurn> = Keys.map {
    required("kind", ANYTHING)
    required("on", ANYTHING)
    val ability = optional("ability", Values.oneOf(Words.abilities))
    when {
        !has("ability") -> Feature.Activation.Effect.Lasting.Change.OpenToAttacks
        else -> ability?.let(Feature.Activation.Effect.Lasting.Change::AdvantageOnAttacks)
    }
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
