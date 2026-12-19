package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A short line of what [item] does, worked out for the creature with [numbers]: a weapon's damage and properties, "1d8
 * slashing, Versatile"; armour's Armor Class and type, "AC 14 + Dex (max 2), medium"; a shield's bonus; what a potion
 * heals, "Heals 2d4 + 2"; empty for anything else.
 */
internal fun Rulebook.summaryOf(item: ContentId, numbers: Numbers): String {
    weapon(item)?.let { weapon ->
        return (listOf(weapon.baseDamage.words) + weapon.properties.map { it.words }).joinToString(", ")
    }
    armor(item)?.let { armor -> return "AC ${armor.base}${armor.dexterity.words}, ${armor.type.name.lowercase()}" }
    shield(item)?.let { return "+${it.bonus} AC" }
    val healing = item(item)?.healing ?: return ""
    val dice = healing.diceFor(numbers)?.let { "${it.count}d${it.die.sides}" }
    val bonus = healing.bonusFor(numbers).takeIf { it != 0 }?.toString()
    return "Heals ${listOfNotNull(dice, bonus).joinToString(" + ")}"
}

private val Weapon.BaseDamage.words: String
    get() = when (this) {
        is Weapon.BaseDamage.Rolled -> "${dice.count}d${dice.die.sides} ${type.words}"
        is Weapon.BaseDamage.Flat -> "$points ${type.words}"
    }

/** A property as a weapon's line names it: "Two Handed". */
private val Weapon.Property.words: String get() = name.replace(CAPITAL, " $1").trim()

private val Armor.Dexterity.words: String
    get() = when (this) {
        Armor.Dexterity.Ignored -> ""
        Armor.Dexterity.Added -> " + Dex"
        is Armor.Dexterity.AddedUpTo -> " + Dex (max $max)"
    }

private val CAPITAL = Regex("([A-Z])")
