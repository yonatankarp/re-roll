package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.ArmorTraining
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

private fun unarmoredDefense(name: String, vararg added: Ability, withShield: Boolean, base: Int = 10) =
    Feature(featureId(name), "Unarmored Defense", listOf(Passive.UnarmoredDefense(base, added.toList(), withShield)), null, emptyList())

private val MONK = characterClass(
    "srd52:class/monk",
    grants = mapOf(Level.of(1) to listOf(unarmoredDefense("monk-unarmored-defense", Dexterity, Wisdom, withShield = false))),
)

private val SHIELDED_BARBARIAN = characterClass(
    "srd52:class/barbarian",
    armor = ArmorTraining(setOf(Armor.Type.Light, Armor.Type.Medium), shields = true),
    grants = mapOf(Level.of(1) to listOf(unarmoredDefense("unarmored-defense", Dexterity, Constitution, withShield = true))),
)

private val HIGH_BASE_CLASS = characterClass(
    "srd52:class/monk",
    grants = mapOf(Level.of(1) to listOf(unarmoredDefense("high-base", Dexterity, withShield = true, base = 13))),
)

/** A level 1 monk with Dexterity 16, Constitution 13 and Wisdom 14 (or [wisdom]), in [gear]. */
private fun theMonk(gear: List<Character.Equipped>, wisdom: Int = 14, characterClass: CharacterClass = MONK) = Character(
    buildOf(abilityScores(10, 14, 12, 10, wisdom, 10), SOLDIER, mapOf(Dexterity to 2, Constitution to 1), listOf(level(characterClass)))
        .built(),
    gear,
)

/** A level 1 barbarian with Dexterity 16 and Constitution 17, in [gear]. */
private fun theBarbarian(gear: List<Character.Equipped>) = Character(
    buildOf(abilityScores(10, 14, 16, 10, 10, 10), SOLDIER, mapOf(Dexterity to 2, Constitution to 1), listOf(level(SHIELDED_BARBARIAN)))
        .built(),
    gear,
)

class CharacterUnarmoredDefenseTest {
    @Test
    fun `a monk wearing nothing adds its wisdom modifier to ten and its dexterity modifier`() {
        // Given: 10, Dexterity +3, Wisdom +2
        val expected = 15

        // When
        val actual = theMonk(gear = emptyList()).armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk holding a shield loses its unarmored defense`() {
        // Given: 10 and Dexterity +3, the shield untrained
        val expected = 13

        // When
        val actual = theMonk(gear = listOf(shield)).armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk in armour has the armours armor class`() {
        // Given: leather 11 and Dexterity +3
        val expected = 14

        // When
        val actual = theMonk(gear = listOf(leather)).armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk whose wisdom takes away keeps ten and its dexterity modifier`() {
        // Given: Wisdom 8, so 10, Dexterity +3, Wisdom -1 is 12 against 13
        val expected = 13

        // When
        val actual = theMonk(gear = emptyList(), wisdom = 8).armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian wearing nothing adds its constitution modifier to ten and its dexterity modifier`() {
        // Given: 10, Dexterity +3, Constitution +3
        val expected = 16

        // When
        val actual = theBarbarian(gear = emptyList()).armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian keeps its unarmored defense with a shield`() {
        // Given: 16 and the shield's 2
        val expected = 18

        // When
        val actual = theBarbarian(gear = listOf(shield)).armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian in armour has the armours armor class though its own would be better`() {
        // Given: leather 11, Dexterity +3 and the shield's 2, against 18 without the leather
        val expected = 16

        // When
        val actual = theBarbarian(gear = listOf(leather, shield)).armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base other than ten counts as written`() {
        // Given: 13 and Dexterity +3
        val expected = 16

        // When
        val actual = theMonk(gear = emptyList(), characterClass = HIGH_BASE_CLASS).armorClass

        // Then
        assertEquals(expected, actual)
    }
}
