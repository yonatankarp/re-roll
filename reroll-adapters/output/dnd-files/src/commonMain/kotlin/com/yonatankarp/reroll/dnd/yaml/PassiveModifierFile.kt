package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A modifier a feature has all the time, by its `kind`, as the passives the rules play: Resistance to a damage type,
 * Advantage on checks with some skills (one passive for each), a Climb Speed, a base Armor Class without armour (as
 * Unarmored Defense's), breathing underwater, and a bonus to Armor Class in armour, to
 * Initiative by the Proficiency Bonus, to Speed, to the Hit Point maximum by the character level, or to checks with a
 * skill, Darkvision, attacks made magical, and the least the d20 of a check made with proficiency counts as. A modifier with any piece the rules do not play is left out whole, and each piece told.
 */
internal val PASSIVE_MODIFIER: Reads<List<Passive>> = kinded(
    mapOf(
        "bonus" to { bonus() },
        "resistance" to { required("damage", Values.oneOf(Words.damageTypes))?.let { listOf(Passive.Resistance(it)) } },
        "advantage" to { advantage() },
        "movementMode" to { movementMode() },
        "waterBreathing" to { listOf(Passive.WaterBreathing) },
        "sense" to { sense() },
        "acFormula" to { unarmoredDefense() },
        "magicalAttacks" to { magicalAttacks() },
        "checkFloor" to { checkFloor() },
    ),
    KnownKinds.modifiers,
)

// What a bonus is added to, of those the rules play.
private enum class BonusTo { ArmorClass, Initiative, Speed, HitPointMaximum, Checks }

private val BONUS_TO = mapOf(
    "ac" to BonusTo.ArmorClass,
    "initiative" to BonusTo.Initiative,
    "speed" to BonusTo.Speed,
    "maxHp" to BonusTo.HitPointMaximum,
    "checks" to BonusTo.Checks,
)

private fun Keys.bonus(): List<Passive>? {
    val to = required("to", Values.oneOf(BONUS_TO, setOf("attacks", "saves", "attacksAgainst", "spellDc")))
    val checkBonus = if (to == BonusTo.Checks) required("amount", CHECK_AMOUNT) else null
    val amount = if (to == BonusTo.Checks) null else required("amount", Values.checked(AMOUNT))
    val skill = optional("skill", Values.oneOf(Words.skills))
    val inArmor = optional("armor", Values.oneOf(mapOf("any" to Unit), setOf("heavy"))) != null
    notPlayedWhenTrue(*KnownKeys.bonusModifierWhenTrue)
    notPlayed(*KnownKeys.bonusModifier.without("skill", "armor"))
    if (skill != null && to != BonusTo.Checks) notPlayed("skill")
    if (inArmor && to != BonusTo.ArmorClass) notPlayed("armor")
    val passive = when (to) {
        BonusTo.ArmorClass -> AmountShapes.flat(amount)?.takeIf { inArmor }?.let(Passive::ArmorClassInArmor)
        BonusTo.Initiative -> Passive.ProficiencyToInitiative.takeIf { AmountShapes.termAlone(amount, "proficiency") }
        BonusTo.Speed -> AmountShapes.flat(amount)?.takeIf { it >= 1 }?.let(Passive::SpeedBonus)
        BonusTo.HitPointMaximum -> Passive.HitPointPerLevel.takeIf { AmountShapes.termAlone(amount, "level") }
        BonusTo.Checks -> skill?.let { checkBonus?.let { bonus -> Passive.CheckBonus(it, bonus) } }
        null -> null
    }
    // A bonus to armour class out of armour, or to every check, is told by what it is added to; one of an amount the
    // rules do not play this way, by its amount.
    if (passive == null && to != null && allPlayed && (amount != null || checkBonus != null)) {
        when {
            to == BonusTo.ArmorClass && !inArmor -> tellAt("to", "ac")
            to == BonusTo.Checks && skill == null -> tellAt("to", "checks")
            else -> notPlayed("amount")
        }
    }
    return passive?.let(::listOf)?.takeIf { allPlayed }
}

// What a bonus to checks adds: a `bonus` that rolls no dice. Dice, rolled alone or with a bonus, are told, which leaves
// the modifier out; an amount that writes neither misses its bonus.
internal val CHECK_AMOUNT: Reads<Formula> = Keys.map {
    val rolls = KnownKeys.rolled.any(::has)
    val bonus = if (rolls) optional("bonus", FORMULA) else required("bonus", FORMULA)
    notPlayed(*KnownKeys.rolled)
    bonus
}

private val ON_CHECKS = mapOf("checks" to Unit)

private fun Keys.advantage(): List<Passive>? {
    val on = required("on", Values.oneOf(ON_CHECKS, setOf("attacks", "saves", "attacksAgainst")))
    val skills = optional("skills", Values.list(Values.oneOf(Words.skills), atLeastOne = true))
    notPlayedWhenTrue(*KnownKeys.advantageWhenTrue)
    notPlayed(*KnownKeys.advantage.without("skills"))
    // Advantage on every check, with no skill named, is not played.
    if (on != null && skills == null && !has("skills")) tellWhole("advantage")
    return skills?.map(Passive::AdvantageOnChecks)?.takeIf { on != null && allPlayed }
}

private fun Keys.movementMode(): List<Passive>? {
    val mode = required("mode", Values.oneOf(mapOf("climb" to Passive.ClimbSpeed, "swim" to Passive.SwimSpeed), setOf("fly", "burrow")))
    notPlayed("feet", "times")
    notPlayedWhenTrue("hover", "ceiling")
    return mode?.let { listOf(it) }?.takeIf { allPlayed }
}

// Darkvision this far, as a species' 60 feet; another sense, or Darkvision added to what the bearer has, is told.
private fun Keys.sense(): List<Passive>? {
    val darkvision = required("sense", Values.oneOf(mapOf("darkvision" to Unit), setOf("blindsight", "truesight", "xray")))
    val feet = required("feet", Values.whole(least = LEAST_SENSE))
    notPlayed("extend")
    return feet?.takeIf { darkvision != null }?.let { listOf(Passive.Darkvision(it)) }?.takeIf { allPlayed }
}

private const val LEAST_SENSE = 5

// An ability modifier a base Armor Class adds; any other term is told.
private val ABILITY_TERM: Reads<Ability> = kinded(
    mapOf("abilityMod" to { required("ability", Values.oneOf(Words.abilities)) }),
    setOf("proficiency", "classLevel", "scaling", "spellSaveDc", "level", "bestAbilityMod", "spellMod", "abilityScore", "maxHp", "dealt", "slotLevel"),
)

// A base Armor Class and the ability modifiers it adds; a least, or any other term, is told, and the modifier left
// out whole by its reader.
private val UNARMORED_FORMULA: Reads<Pair<Int, List<Ability>>> = Keys.map {
    val base = optional("base", Values.whole()) ?: 0
    val added = optional("add", Values.list(ABILITY_TERM)).orEmpty()
    notPlayed("min")
    base to added
}

// A base Armor Class while wearing no armour, as Unarmored Defense's, held with a Shield too unless `noShield`. One
// that holds in armour too (`unarmored` not written) is told whole.
private fun Keys.unarmoredDefense(): List<Passive>? {
    val formula = required("formula", UNARMORED_FORMULA)
    val unarmored = optional("unarmored", Values.trueOrFalse) == true
    val noShield = optional("noShield", Values.trueOrFalse) == true
    if (formula != null && !unarmored) tellWhole("acFormula")
    return formula?.let { (base, added) -> listOf(Passive.UnarmoredDefense(base, added, withShield = !noShield)) }
}

// The least the d20 of a check made with proficiency counts as, as Reliable Talent's. One on every check, or on an
// ability's, is told.
private fun Keys.checkFloor(): List<Passive>? {
    val least = required("value", Values.whole(least = LEAST_CHECK_FLOOR, most = D20Face.TWENTY.value))?.let(D20Face::of)
    val proficient = optional("proficient", Values.trueOrFalse) == true
    notPlayed("ability")
    if (!proficient) tellWhole("checkFloor")
    return least?.let { listOf(Passive.CheckFloor(it)) }?.takeIf { allPlayed }
}

// A d20 always shows 1 at the least, so a floor is above it.
private const val LEAST_CHECK_FLOOR = 2

private val MAGICAL_WITH = mapOf(
    "weapons" to Passive.MagicalAttacks.Scope.Weapons,
    "unarmedStrike" to Passive.MagicalAttacks.Scope.UnarmedStrike,
    "naturalWeapons" to Passive.MagicalAttacks.Scope.NaturalWeapons,
    "ammunition" to Passive.MagicalAttacks.Scope.Ammunition,
    "bowArrows" to Passive.MagicalAttacks.Scope.BowArrows,
)

// The attacks a passive makes magical. Any other scope, as a subclass's chosen weapons or a form's natural weapons the
// rules do not know of, is told, so those attacks stay nonmagical.
private fun Keys.magicalAttacks(): List<Passive>? {
    val with = required("with", Values.text) ?: return null
    val scope = MAGICAL_WITH[with] ?: return tellAt("with", with)
    return listOf(Passive.MagicalAttacks(scope))
}
