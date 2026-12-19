package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import kotlin.test.Test
import kotlin.test.assertEquals

// Hit points of an acolyte with a Constitution of 14 unless the test says otherwise.
class CharacterBuildHitPointsTest {
    @Test
    fun `a level 1 character has its hit die maximum and its constitution modifier`() {
        // Given
        val expected = 10

        // When
        val actual = anAcolyte(levels(CLERIC, 1)).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each level after the first adds the hit die fixed value and the constitution modifier`() {
        // Given
        val expected = 143

        // When
        val actual = anAcolyte(levels(CLERIC, 20)).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a negative constitution modifier counts at every level`() {
        // Given
        val expected = 2

        // When
        val actual = anAcolyte(levels(WIZARD, 3), constitution = 3).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a constitution of 1 can bring hit points below one`() {
        // Given
        val expected = -1

        // When
        val actual = anAcolyte(levels(WIZARD, 3), constitution = 1).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a constitution of 20 adds five at every level`() {
        // Given
        val expected = 26

        // When
        val actual = anAcolyte(levels(FIGHTER, 2), constitution = 20).built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a constitution raised at level 2 counts for level 1 too`() {
        // Given
        val expected = 22
        val build = anAcolyte(listOf(level(FIGHTER), level(FIGHTER, increase(Constitution to 2))), constitution = 14)

        // When
        val actual = build.built().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character takes the die maximum at its first level only and each class fixed value after`() {
        // Given
        val table = listOf(
            levelsIn(CLERIC to 1, WIZARD to 2) to 22,
            levelsIn(CLERIC to 1, FIGHTER to 1, CLERIC to 1) to 25,
            levelsIn(CLERIC to 1, FIGHTER to 1, WIZARD to 1) to 24,
            levelsIn(CLERIC to 2, FIGHTER to 1) to 25,
            levelsIn(CLERIC to 1, PALADIN to 3) to 34,
            levelsIn(PALADIN to 2, RANGER to 2) to 36,
            levelsIn(ROGUE to 1, WIZARD to 1) to 16,
            levelsIn(CLERIC to 1, WARLOCK to 2) to 24,
            levelsIn(WARLOCK to 2, CLERIC to 1) to 24,
            levelsIn(CLERIC to 1, WIZARD to 1, WARLOCK to 2) to 30,
            levelsIn(CLERIC to 1, WARLOCK to 3) to 31,
            levelsIn(PALADIN to 2, WARLOCK to 1) to 27,
            levelsIn(SORCERER to 1, WARLOCK to 5) to 43,
            levelsIn(CLERIC to 10, PALADIN to 10) to 153,
            levelsIn(WARLOCK to 1) to 10,
            levelsIn(WARLOCK to 3) to 24,
        )
        val expected = table.map { (_, hitPoints) -> hitPoints }

        // When
        val actual = table.map { (levels, _) -> anAcolyte(levels).built().maxHp }

        // Then
        assertEquals(expected, actual)
    }
}
