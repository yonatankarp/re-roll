package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.kernel.content.ContentId

// What a new character carries. Everyone starts with the best gear it can use and afford, and a caster with a
// Spellcasting Focus of the kind its class casts with; the class's and the background's equipment tables, and money,
// are not played.

/** Chain Mail's price in copper, the dearest item of any class's starting equipment. */
private const val STARTING_ITEM_MAX_CP = 7500

private const val UNARMOURED = 10

/**
 * The gear a character of [characterClass] with [abilities] starts with, each item the content lists costing at most
 * Chain Mail's price (an item with no price is never starting gear): the melee weapon it is proficient with that hits hardest on average, counting
 * twice the modifier it attacks with (a Two-Handed one only without a shield), the hardest hitting ranged weapon it is
 * proficient with, the armour of a type it is trained with that gives the highest Armor Class, if that beats 10 plus
 * its Dexterity modifier, and the first shield, if it is trained with shields. A Heavy weapon its Strength (melee) or
 * Dexterity (ranged) score is under 13 for, which it would attack with at Disadvantage, is passed over while another is
 * left to pick from. On a tie, the first in the content's order.
 */
internal fun Rulebook.startingGear(characterClass: CharacterClass, abilities: AbilityScores): List<ContentId> {
    val dexterity = abilities[Ability.Dexterity].modifier
    val strength = abilities[Ability.Strength].modifier
    fun affordable(id: ContentId) = listed(id) && item(id)?.cost?.let { it.copper <= STARTING_ITEM_MAX_CP } == true
    val armourWorn = armour.filter { (id, armor) -> affordable(id) && characterClass.armorTraining.covers(armor) }
        .maxByOrNull { (_, armor) -> armor.armorClass(dexterity) }
        ?.takeIf { (_, armor) -> armor.armorClass(dexterity) > UNARMOURED + dexterity }
    val shield = shields.keys.firstOrNull { characterClass.armorTraining.shields && affordable(it) }
    val proficient = weapons.filter { (id, weapon) -> affordable(id) && characterClass.weaponTraining.covers(weapon) }
    val melee = proficient
        .filter { (_, weapon) -> Weapon.Property.Ammunition !in weapon.properties }
        .filter { (_, weapon) -> shield == null || Weapon.Property.TwoHanded !in weapon.properties }
        .wieldable(abilities)
        .maxByOrNull { (_, weapon) ->
            val modifier = if (Weapon.Property.Finesse in weapon.properties) maxOf(dexterity, strength) else strength
            weapon.averageDamage + 2 * modifier
        }
    val ranged = proficient.filter { (_, weapon) -> Weapon.Property.Ammunition in weapon.properties }
        .wieldable(abilities)
        .maxByOrNull { (_, weapon) -> weapon.averageDamage }
    return listOfNotNull(melee?.key, ranged?.key, armourWorn?.key, shield)
}

/** [this] weapons without those too heavy for [abilities], or all of them where every one is. */
private fun Map<ContentId, Weapon>.wieldable(abilities: AbilityScores): Map<ContentId, Weapon> =
    filterValues { !it.tooHeavyFor(abilities) }.ifEmpty { this }

/**
 * The tools a character of [characterClass] with [background] starts with: the class's that the content has, then the
 * background's, each once, priced or not, as they are named.
 */
internal fun Rulebook.startingTools(characterClass: CharacterClass, background: Background): List<ContentId> =
    (characterClass.tools.filter { item(it) != null } + listOfNotNull(background.tool)).distinct()

/**
 * The Spellcasting Focus a character of [characterClass] starts with: the first item the content lists of the kind the
 * class casts with; null for a class that names none, or where the content lists none.
 */
internal fun Rulebook.startingFocus(characterClass: CharacterClass): ContentId? = characterClass.focus?.let(::firstFocus)

/**
 * What a new character of [characterClass] with [background] and [abilities] sets out with: its gear, its
 * Spellcasting Focus, then its tools.
 */
internal fun Rulebook.startingKit(characterClass: CharacterClass, background: Background, abilities: AbilityScores): List<ContentId> =
    startingGear(characterClass, abilities) + listOfNotNull(startingFocus(characterClass)) + startingTools(characterClass, background)
