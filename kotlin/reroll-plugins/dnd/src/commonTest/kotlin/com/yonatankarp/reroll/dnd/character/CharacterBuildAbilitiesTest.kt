package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Answer.Abilities.Cap
import kotlin.test.Test
import kotlin.test.assertEquals

// The scores of a soldier fighter after its increases, in the order Strength to Charisma.
class CharacterBuildAbilitiesTest {
    @Test
    fun `a build with no increase keeps its base scores`() {
        // Given
        val expected = listOf(15, 13, 14, 8, 12, 10)

        // When
        val actual = buildOf(SCORES).built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the background raises one ability by 2 and another by 1`() {
        // Given
        val expected = listOf(17, 13, 15, 8, 12, 10)

        // When
        val actual = buildOf(SCORES, increase = mapOf(Strength to 2, Constitution to 1)).built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the background raises three abilities by 1`() {
        // Given
        val expected = listOf(16, 14, 15, 8, 12, 10)
        val build = buildOf(SCORES, increase = mapOf(Strength to 1, Dexterity to 1, Constitution to 1))

        // When
        val actual = build.built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the background increase stops at 20`() {
        // Given
        val expected = listOf(20, 13, 14, 8, 12, 10)

        // When
        val actual = buildOf(strength(19), increase = mapOf(Strength to 2)).built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the background increase leaves a 20 as it is`() {
        // Given
        val expected = listOf(20, 13, 14, 8, 12, 10)

        // When
        val actual = buildOf(strength(20), increase = mapOf(Strength to 2)).built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the background increase does not lower a score above 20`() {
        // Given
        val expected = listOf(22, 13, 14, 8, 12, 10)

        // When
        val actual = buildOf(strength(22), increase = mapOf(Strength to 2)).built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase with a cap of 30 raises a score the background brought to 20`() {
        // Given
        val expected = listOf(21, 13, 14, 8, 12, 10)
        val build = buildOf(
            strength(19), increase = mapOf(Strength to 2),
            levels = listOf(level(FIGHTER, increase(Strength to 1, cap = Cap.Thirty))),
        )

        // When
        val actual = build.built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase with a cap of 20 does not raise a score the background brought to 20`() {
        // Given
        val expected = listOf(20, 13, 14, 8, 12, 10)
        val build = buildOf(
            strength(19), increase = mapOf(Strength to 2),
            levels = listOf(level(FIGHTER, increase(Strength to 1))),
        )

        // When
        val actual = build.built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase with a cap of 30 stops at 30`() {
        // Given
        val expected = listOf(30, 13, 14, 8, 12, 10)
        val build = buildOf(strength(29), levels = listOf(level(FIGHTER, increase(Strength to 2, cap = Cap.Thirty))))

        // When
        val actual = build.built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `increases at several levels and several at one level add up to the cap`() {
        // Given
        val expected = listOf(15, 13, 14, 8, 12, 20)
        val build = buildOf(
            abilityScores(15, 13, 14, 8, 12, 15),
            levels = listOf(
                level(FIGHTER, increase(Charisma to 2)),
                level(FIGHTER, increase(Charisma to 2), increase(Charisma to 1)),
            ),
        )

        // When
        val actual = build.built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a later increase with a cap of 20 does not lower a score raised to 21`() {
        // Given
        val expected = listOf(15, 13, 14, 8, 21, 10)
        val build = buildOf(
            abilityScores(15, 13, 14, 8, 20, 10),
            levels = listOf(
                level(FIGHTER, increase(Wisdom to 1, cap = Cap.Thirty)),
                level(FIGHTER, increase(Wisdom to 1)),
            ),
        )

        // When
        val actual = build.built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one increase may raise all six abilities`() {
        // Given
        val expected = listOf(16, 14, 15, 9, 13, 11)
        val oneToEach = increase(*Ability.entries.map { it to 1 }.toTypedArray())
        val build = buildOf(SCORES, levels = listOf(level(FIGHTER, oneToEach)))

        // When
        val actual = build.built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skills answer raises no ability`() {
        // Given
        val expected = listOf(15, 13, 14, 8, 12, 10)

        // When
        val actual = buildOf(SCORES, levels = listOf(level(FIGHTER, skills(Arcana)))).built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a score of 1 is raised like any other`() {
        // Given
        val expected = listOf(15, 13, 14, 3, 12, 10)
        val build = buildOf(abilityScores(15, 13, 14, 1, 12, 10), SAGE, mapOf(Intelligence to 2))

        // When
        val actual = build.built().abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val SCORES = abilityScores(15, 13, 14, 8, 12, 10)

        fun strength(score: Int) = abilityScores(score, 13, 14, 8, 12, 10)
    }
}
