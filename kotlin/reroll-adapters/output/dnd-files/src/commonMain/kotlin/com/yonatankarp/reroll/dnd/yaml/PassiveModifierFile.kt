package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A modifier a feature has all the time, by its `kind`, as the passives the rules play: Resistance to a damage type,
 * Advantage on checks with some skills (one passive for each), a Climb Speed, and a bonus to Armor Class in armour, to
 * Initiative by the Proficiency Bonus, to Speed, to the Hit Point maximum by the character level, or to checks with a
 * skill, and Darkvision. A modifier with any piece the rules do not play is left out whole, and each piece told.
 */
internal val PASSIVE_MODIFIER: Reads<List<Passive>> = kinded(
    mapOf(
        "bonus" to { bonus() },
        "resistance" to { required("damage", Values.oneOf(Words.damageTypes))?.let { listOf(Passive.Resistance(it)) } },
        "advantage" to { advantage() },
        "movementMode" to { movementMode() },
        "sense" to { sense() },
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

// The ways an amount rolls dice, none of which a check bonus plays.
private val CHECK_BONUS: Reads<Formula> = Keys.map {
    notPlayed(*KnownKeys.rolled)
    required("bonus", FORMULA)?.takeIf { allPlayed }
}

private fun Keys.bonus(): List<Passive>? {
    val to = required("to", Values.oneOf(BONUS_TO, setOf("attacks", "saves", "attacksAgainst", "spellDc")))
    val checkBonus = if (to == BonusTo.Checks) required("amount", CHECK_BONUS) else null
    val amount = if (to == BonusTo.Checks) null else required("amount", Values.checked(AMOUNT))
    val skill = optional("skill", Values.oneOf(Words.skills))
    val inArmor = optional("armor", Values.oneOf(mapOf("any" to Unit), setOf("heavy"))) != null
    notPlayedWhenTrue("once", "subtract", "melee", "ranged", "concentration")
    notPlayed("tool", "ability", "weapon", "modes")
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
    val climb = required("mode", Values.oneOf(mapOf("climb" to Unit), setOf("fly", "burrow", "swim")))
    notPlayed("feet", "times")
    notPlayedWhenTrue("hover", "ceiling")
    return climb?.let { listOf(Passive.ClimbSpeed) }?.takeIf { allPlayed }
}

// Darkvision this far, as a species' 60 feet; another sense, or Darkvision added to what the bearer has, is told.
private fun Keys.sense(): List<Passive>? {
    val darkvision = required("sense", Values.oneOf(mapOf("darkvision" to Unit), setOf("blindsight", "truesight", "xray")))
    val feet = required("feet", Values.whole(least = LEAST_SENSE))
    notPlayed("extend")
    return feet?.takeIf { darkvision != null }?.let { listOf(Passive.Darkvision(it)) }?.takeIf { allPlayed }
}

private const val LEAST_SENSE = 5
