package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Acrobatics
import com.yonatankarp.reroll.dnd.ability.Skill.AnimalHandling
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.ability.Skill.Athletics
import com.yonatankarp.reroll.dnd.ability.Skill.Deception
import com.yonatankarp.reroll.dnd.ability.Skill.History
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Intimidation
import com.yonatankarp.reroll.dnd.ability.Skill.Investigation
import com.yonatankarp.reroll.dnd.ability.Skill.Medicine
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Persuasion
import com.yonatankarp.reroll.dnd.ability.Skill.Religion
import com.yonatankarp.reroll.dnd.ability.Skill.SleightOfHand
import com.yonatankarp.reroll.dnd.ability.Skill.Stealth
import com.yonatankarp.reroll.dnd.ability.Skill.Survival
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.dnd.spellcasting.slots
import kotlin.test.Test
import kotlin.test.assertEquals

// Everything a build derives for the four pregens and the characters made by taking the first option everywhere,
// level by level: the first level's hit die maximum, the fixed value after, and a caster's slots as they grow.
class PregenBuildTest {
    @Test
    fun `the fighter pregen at levels one to three`() {
        // Given
        val scores = listOf(17, 13, 15, 8, 12, 10)
        val saves = setOf(Strength, Constitution)
        val skills = setOf(Athletics, Intimidation, Perception, Survival, Insight)
        val expected = listOf(
            Derived(scores, 12, SpellSlots.None, classLevels(FIGHTER to 1), saves, skills),
            Derived(scores, 20, SpellSlots.None, classLevels(FIGHTER to 2), saves, skills),
            Derived(scores, 28, SpellSlots.None, classLevels(FIGHTER to 3), saves, skills),
        )

        // When
        val actual = (1..3).map { fighterPregen(it).built().derived() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue pregen at levels one to three`() {
        // Given
        val scores = listOf(8, 17, 14, 12, 14, 10)
        val saves = setOf(Dexterity, Intelligence)
        val skills = setOf(SleightOfHand, Stealth, Perception, Acrobatics, Deception, Investigation, Insight)
        val expected = listOf(
            Derived(scores, 10, SpellSlots.None, classLevels(ROGUE to 1), saves, skills),
            Derived(scores, 17, SpellSlots.None, classLevels(ROGUE to 2), saves, skills),
            Derived(scores, 24, SpellSlots.None, classLevels(ROGUE to 3), saves, skills),
        )

        // When
        val actual = (1..3).map { roguePregen(it).built().derived() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric pregen at levels one to three`() {
        // Given
        val scores = listOf(13, 10, 14, 8, 17, 13)
        val saves = setOf(Wisdom, Charisma)
        val skills = setOf(Insight, Religion, Medicine, Persuasion, Perception)
        val expected = listOf(
            Derived(scores, 10, slots(2), classLevels(CLERIC to 1), saves, skills),
            Derived(scores, 17, slots(3), classLevels(CLERIC to 2), saves, skills),
            Derived(scores, 24, slots(4, 2), classLevels(CLERIC to 3), saves, skills),
        )

        // When
        val actual = (1..3).map { clericPregen(it).built().derived() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard pregen at levels one to three`() {
        // Given
        val scores = listOf(8, 14, 14, 17, 12, 10)
        val saves = setOf(Intelligence, Wisdom)
        val skills = setOf(Arcana, History, Investigation, Insight, Perception)
        val expected = listOf(
            Derived(scores, 8, slots(2), classLevels(WIZARD to 1), saves, skills),
            Derived(scores, 14, slots(3), classLevels(WIZARD to 2), saves, skills),
            Derived(scores, 20, slots(4, 2), classLevels(WIZARD to 3), saves, skills),
        )

        // When
        val actual = (1..3).map { wizardPregen(it).built().derived() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter made of first options at levels one and three`() {
        // Given
        val scores = listOf(15, 14, 13, 14, 11, 8)
        val saves = setOf(Strength, Constitution)
        val skills = setOf(Insight, Religion, Acrobatics, AnimalHandling)
        val expected = listOf(
            Derived(scores, 11, SpellSlots.None, classLevels(FIGHTER to 1), saves, skills),
            Derived(scores, 25, SpellSlots.None, classLevels(FIGHTER to 3), saves, skills),
        )

        // When
        val actual = listOf(1, 3).map { createdFighter(it).built().derived() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue made of first options at levels one and three`() {
        // Given
        val scores = listOf(15, 14, 13, 14, 11, 8)
        val saves = setOf(Dexterity, Intelligence)
        val skills = setOf(Insight, Religion, Acrobatics, Athletics, Deception, Intimidation)
        val expected = listOf(
            Derived(scores, 9, SpellSlots.None, classLevels(ROGUE to 1), saves, skills),
            Derived(scores, 21, SpellSlots.None, classLevels(ROGUE to 3), saves, skills),
        )

        // When
        val actual = listOf(1, 3).map { createdRogue(it).built().derived() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric made of first options at levels one and three`() {
        // Given
        val scores = listOf(15, 14, 13, 14, 11, 8)
        val saves = setOf(Wisdom, Charisma)
        val skills = setOf(Insight, Religion, History, Medicine)
        val expected = listOf(
            Derived(scores, 9, slots(2), classLevels(CLERIC to 1), saves, skills),
            Derived(scores, 21, slots(4, 2), classLevels(CLERIC to 3), saves, skills),
        )

        // When
        val actual = listOf(1, 3).map { createdCleric(it).built().derived() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard made of first options at levels one and three`() {
        // Given
        val scores = listOf(15, 14, 13, 14, 11, 8)
        val saves = setOf(Intelligence, Wisdom)
        val skills = setOf(Insight, Religion, Arcana, History)
        val expected = listOf(
            Derived(scores, 7, slots(2), classLevels(WIZARD to 1), saves, skills),
            Derived(scores, 17, slots(4, 2), classLevels(WIZARD to 3), saves, skills),
        )

        // When
        val actual = listOf(1, 3).map { createdWizard(it).built().derived() }

        // Then
        assertEquals(expected, actual)
    }
}
