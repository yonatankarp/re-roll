package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * What a level of a class asks, by its `kind`: skills to be proficient in, Expertise in skills the character is
 * proficient in, or weapons whose mastery property to use, melee ones only where it says so. Each has an `id`, kept
 * for skills and Expertise, which a level's choices are told apart by, and checked for weapons. A choice of a subclass, a feat, weapons, tools, spells, a spellcasting ability, an option or a variant
 * is not played yet, nor is Expertise in any skill, a pick of a skill or its Expertise, a bonus to checks with the
 * skills picked, or picks changed after a rest; such a choice is told and not asked.
 */
internal val CLASS_CHOICE: Reads<CharacterClass.Choice> = kinded(
    mapOf(
        "skills" to { skills() },
        "weaponMastery" to { weaponMastery() },
    ),
    KnownKinds.choices,
)

private fun Keys.skills(): CharacterClass.Choice? {
    val id = required("id", Values.text)
    val count = required("count", Values.whole(least = 1))
    val from = required("from", Values.list(Values.oneOf(Words.skills), atLeastOne = true))
    val expertise = optional("expertise", Values.oneOf(EXPERTISE, setOf(ANY_SKILL)))
    notPlayed("orExpertise", "swap", "bonus")
    val played = !has("orExpertise") && !has("swap") && !has("bonus") && (expertise != null || !has("expertise"))
    return when {
        id == null || count == null || from == null || !played -> null
        expertise == null -> CharacterClass.Choice.Skills(count, from, id)
        else -> CharacterClass.Choice.Expertise(count, from, id)
    }
}

private fun Keys.weaponMastery(): CharacterClass.Choice? {
    required("id", Values.text)
    val count = required("count", Values.whole(least = 1))
    val melee = optional("melee", Values.trueOrFalse)
    notPlayed("swap")
    return if (count != null && !has("swap")) CharacterClass.Choice.WeaponMastery(count, melee == true) else null
}

private const val ANY_SKILL = "any"

// Expertise in skills the character is proficient in, the one kind of Expertise played.
private val EXPERTISE = mapOf("proficient" to Unit)
