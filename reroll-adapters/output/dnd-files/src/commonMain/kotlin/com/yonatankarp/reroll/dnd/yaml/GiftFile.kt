package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic

/** What a spell landing without a roll gives each creature it strikes, as the rules play it. */
internal sealed interface Gift {
    /** Darts, each dealing [damage]. */
    class Darts(val damage: Damage) : Gift

    /** Dice added to rolls while its caster keeps Concentration, as Bless's. */
    class Bonuses(bonuses: List<RollBonus>) : Gift {
        val bonuses: List<RollBonus> = bonuses.toList()
    }

    /** Dice added to its checks with a skill its caster picks, while its caster keeps Concentration. */
    class Guides(val guidance: Automatic.Guidance) : Gift

    /** Hit Points regained: [dice] and its caster's spellcasting ability modifier. */
    class Heals(val dice: DiceExpression) : Gift

    class Wards(val ward: Automatic.Ward) : Gift

    class Toughens(val toughness: Automatic.Toughness) : Gift

    class Cures(val cure: Automatic.Cure) : Gift

    class Marks(val mark: Automatic.Mark) : Gift

    class Favors(val favor: Automatic.Favor) : Gift

    /** Hit Points a dead creature returns to life with, as Revivify's 1. */
    class Revives(val hp: Int) : Gift

    /** A light or a darkness its caster sheds. */
    class Glows(val glows: Automatic.Glows) : Gift

    /** A dying creature made Stable. */
    data object Stabilizes : Gift
}

/**
 * What one effect of a spell landing without a roll gives, as far as the rules read it: a modifier for as long as it
 * lasts, under the [Lasting.option] its caster picks it by if any, healing, or the end of conditions. A spell gives what
 * its effects make together.
 */
internal sealed interface Part {
    class Lasting(val modifier: Given, val lasts: Lasts, val option: String? = null) : Part

    /** [dice] added to checks with the one of the [skills] its caster picks, none of them read yet. */
    class Guides(val dice: DiceExpression, val lasts: Lasts, val skills: List<Skill> = emptyList()) : Part

    class Heal(val dice: DiceExpression) : Part

    class FlatHeal(val points: Int) : Part

    /** One condition ended or more. */
    class Cure(val conditions: Set<Condition>) : Part

    /** A light or a darkness its caster sheds. */
    class Glows(val glows: Automatic.Glows) : Part

    /** A dying creature made Stable. */
    data object Stabilize : Part
}

/** A modifier one effect gives, before how long it lasts is known. */
internal sealed interface Given {
    class Roll(val bonus: RollBonus) : Given

    class ArmorBonus(val bonus: Int) : Given

    class MaxHp(val points: Int) : Given

    class BaseArmor(val base: Int) : Given

    /** Dice of [type] the caster's hits on the bearer deal more. */
    class Mark(val dice: DiceExpression, val type: DamageType) : Given

    /** Dice of [type] the bearer's own weapon hits deal more. */
    class Favor(val dice: DiceExpression, val type: DamageType) : Given

    /** Disadvantage on the bearer's checks with [ability]. */
    class Hindrance(val ability: Ability) : Given
}

private const val LEAST_BASE_ARMOR = 10

private val UNTIL_NEXT_TURN_STARTS = Lasts.Until("yourNextTurnStart")

/**
 * What a spell's effects give together, if they make one gift the rules know: a mark under Concentration, alone or with
 * the abilities it may hinder for as long, each under its own name as the option, a favor for whole minutes, dice added to rolls under Concentration,
 * or to checks with a skill its caster picks,
 * healing of dice and the spellcasting modifier, a base Armor Class without armour for minutes, Armor Class raised until
 * the caster's next turn or under Concentration, a raised Hit Point maximum healed by as much, conditions ended, or a
 * light or a darkness shed.
 */
internal fun giftOf(parts: List<Part>): Gift? {
    if (parts.any { it is Part.Lasting && it.option != null }) return hinderingMarkOf(parts)?.let(Gift::Marks)
    val heldRolls = parts.mapNotNull(::heldRoll)
    val one = parts.singleOrNull()
    return when {
        one is Part.Lasting && one.modifier is Given.Favor -> favorOf(one.modifier, one.lasts)?.let(Gift::Favors)
        parts.isNotEmpty() && heldRolls.size == parts.size -> Gift.Bonuses(heldRolls)
        one is Part.Guides -> Gift.Guides(Automatic.Guidance(one.dice, one.skills)).takeIf { one.lasts is Lasts.Concentration }
        one is Part.Heal -> Gift.Heals(one.dice)
        one is Part.Cure -> Gift.Cures(Automatic.Cure(one.conditions))
        one is Part.FlatHeal -> Gift.Revives(one.points)
        one is Part.Glows -> Gift.Glows(one.glows)
        one == Part.Stabilize -> Gift.Stabilizes
        one is Part.Lasting -> markOf(one.modifier, one.lasts)?.let(Gift::Marks) ?: wardOf(one.modifier, one.lasts)?.let(Gift::Wards)
        else -> toughnessOf(parts)?.let(Gift::Toughens)
    }
}

// Dice added to a roll while its caster keeps Concentration, or nothing for any other part.
private fun heldRoll(part: Part): RollBonus? = when (part) {
    is Part.Lasting -> when (val given = part.modifier) {
        is Given.Roll -> given.bonus.takeIf { part.lasts is Lasts.Concentration }
        is Given.ArmorBonus, is Given.MaxHp, is Given.BaseArmor, is Given.Mark, is Given.Favor, is Given.Hindrance -> null
    }
    is Part.Guides, is Part.Heal, is Part.FlatHeal, is Part.Cure, is Part.Glows, Part.Stabilize -> null
}

private fun wardOf(given: Given, lasts: Lasts): Automatic.Ward? = when (given) {
    is Given.BaseArmor -> (lasts as? Lasts.Minutes)?.let { wholeMinutes(it.minutes) }?.takeIf { given.base >= LEAST_BASE_ARMOR }
        ?.let { Automatic.Ward.BaseArmorClass(given.base, it) }
    is Given.ArmorBonus -> when {
        given.bonus < 1 -> null
        lasts == UNTIL_NEXT_TURN_STARTS -> Automatic.Ward.RaisedArmorClass(given.bonus)
        lasts is Lasts.Concentration -> Automatic.Ward.HeldArmorClass(given.bonus)
        else -> null
    }
    is Given.Roll, is Given.MaxHp, is Given.Mark, is Given.Favor, is Given.Hindrance -> null
}

// A mark held with Concentration, or nothing for any other modifier or duration.
private fun markOf(given: Given, lasts: Lasts): Automatic.Mark? = when (given) {
    is Given.Mark -> Automatic.Mark(given.dice, given.type).takeIf { lasts is Lasts.Concentration }
    is Given.Roll, is Given.ArmorBonus, is Given.MaxHp, is Given.BaseArmor, is Given.Favor, is Given.Hindrance -> null
}

// A mark held with Concentration first, then the abilities it may hinder, each under the option of its own name and held
// as long; nothing for any other shape.
private fun hinderingMarkOf(parts: List<Part>): Automatic.Mark? {
    val first = parts.first() as? Part.Lasting ?: return null
    val mark = first.takeIf { it.option == null }?.let { markOf(it.modifier, it.lasts) } ?: return null
    val hinders = parts.drop(1).map { part ->
        val lasting = part as? Part.Lasting ?: return null
        val ability = (lasting.modifier as? Given.Hindrance)?.ability ?: return null
        ability.takeIf { lasting.lasts == first.lasts && lasting.option == it.name } ?: return null
    }
    return if (hinders.isNotEmpty() && hinders.distinct() == hinders) Automatic.Mark(mark.dice, mark.type, hinders) else null
}

// A favor lasting whole minutes, with no Concentration; nothing for any other duration.
private fun favorOf(given: Given.Favor, lasts: Lasts): Automatic.Favor? = when (lasts) {
    is Lasts.Minutes -> wholeMinutes(lasts.minutes)?.let { Automatic.Favor(given.dice, given.type, it) }
    Lasts.Instant, is Lasts.Concentration, is Lasts.Until, Lasts.Described -> null
}

// A Hit Point maximum raised for minutes, then as many Hit Points regained, as Aid gives.
private fun toughnessOf(parts: List<Part>): Automatic.Toughness? {
    val raised = when (val first = parts.firstOrNull()) {
        is Part.Lasting -> when (val given = first.modifier) {
            is Given.MaxHp -> given.points.takeIf { first.lasts is Lasts.Minutes }
            is Given.Roll, is Given.ArmorBonus, is Given.BaseArmor, is Given.Mark, is Given.Favor, is Given.Hindrance -> null
        }
        is Part.Guides, is Part.Heal, is Part.FlatHeal, is Part.Cure, is Part.Glows, Part.Stabilize, null -> null
    }
    val regained = when (val second = parts.getOrNull(1)) {
        is Part.FlatHeal -> second.points
        is Part.Lasting, is Part.Guides, is Part.Heal, is Part.Cure, is Part.Glows, Part.Stabilize, null -> null
    }
    return if (parts.size == 2 && raised != null && raised >= 1 && regained == raised) Automatic.Toughness(raised) else null
}
