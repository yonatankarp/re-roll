package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Medicine
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Persuasion
import com.yonatankarp.reroll.dnd.ability.Skill.Religion
import com.yonatankarp.reroll.dnd.ability.Skill.Stealth
import kotlin.test.Test
import kotlin.test.assertEquals

// The class levels, saving throws and skills of an acolyte: its background gives Insight and Religion.
class CharacterBuildClassesTest {
    @Test
    fun `levels are counted class by class`() {
        // Given
        val expected = classLevels(CLERIC to 1, FIGHTER to 1, WIZARD to 1)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 1, FIGHTER to 1, WIZARD to 1)).built().classLevels

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `levels of one class taken apart count together`() {
        // Given
        val expected = classLevels(CLERIC to 2, FIGHTER to 1)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 1, FIGHTER to 1, CLERIC to 1)).built().classLevels

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `twenty levels may be split between two classes`() {
        // Given
        val expected = classLevels(CLERIC to 10, PALADIN to 10)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 10, PALADIN to 10)).built().classLevels

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `twenty levels may all be in one class`() {
        // Given
        val expected = classLevels(CLERIC to 20)

        // When
        val actual = anAcolyte(levels(CLERIC, 20)).built().classLevels

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saving throws come from the first class and not from a class taken later`() {
        // Given
        val expected = setOf(Dexterity, Intelligence)

        // When
        val actual = anAcolyte(levelsIn(ROGUE to 1, WIZARD to 1)).built().savingThrows

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer who turns warlock keeps the sorcerer saving throws`() {
        // Given
        val expected = setOf(Constitution, Charisma)

        // When
        val actual = anAcolyte(levelsIn(SORCERER to 1, WARLOCK to 5)).built().savingThrows

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric who turns wizard keeps the cleric saving throws`() {
        // Given
        val expected = setOf(Wisdom, Charisma)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 1, WIZARD to 2)).built().savingThrows

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character with no skill answered has its background skills alone`() {
        // Given
        val expected = setOf(Insight, Religion)

        // When
        val actual = anAcolyte(levelsIn(PALADIN to 2, RANGER to 2)).built().skills

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `skills answered at the first level join the background skills`() {
        // Given
        val expected = setOf(Insight, Religion, Medicine, Persuasion, Perception)
        val firstLevel = level(CLERIC, skills(Medicine, Persuasion), skills(Perception))
        val build = anAcolyte(listOf(firstLevel, level(WIZARD), level(WIZARD)))

        // When
        val actual = build.built().skills

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill answered twice or already given by the background counts once`() {
        // Given
        val expected = setOf(Insight, Religion, Stealth, Arcana)
        val build = anAcolyte(listOf(level(ROGUE, skills(Stealth, Insight)), level(WIZARD, skills(Arcana, Stealth))))

        // When
        val actual = build.built().skills

        // Then
        assertEquals(expected, actual)
    }
}
