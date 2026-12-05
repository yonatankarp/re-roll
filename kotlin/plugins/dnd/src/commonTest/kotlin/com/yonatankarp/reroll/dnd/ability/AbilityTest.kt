package com.yonatankarp.reroll.dnd.ability

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d1.ts (ABILITIES, abilityModifier).
class AbilityTest {
    @Test
    fun theSixAbilitiesComeInTheOrderTheRulesListThem() {
        // Given
        val expected = listOf("Strength", "Dexterity", "Constitution", "Intelligence", "Wisdom", "Charisma")

        // When
        val actual = Ability.entries.map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aScoreAddsOneForEveryTwoPointsAboveTenRoundedDown() {
        // Given
        val table = listOf(
            1 to -5, 2 to -4, 3 to -4, 4 to -3, 5 to -3, 6 to -2, 7 to -2, 8 to -1, 9 to -1, 10 to 0,
            11 to 0, 12 to 1, 13 to 1, 14 to 2, 15 to 2, 16 to 3, 17 to 3, 18 to 4, 19 to 4, 20 to 5,
            21 to 5, 22 to 6, 23 to 6, 24 to 7, 25 to 7, 26 to 8, 27 to 8, 28 to 9, 29 to 9, 30 to 10,
        )
        val expected = table.map { (_, modifier) -> modifier }

        // When
        val actual = table.map { (score, _) -> Ability.Score.of(score).modifier }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aScoreBelowOneOrAboveThirtyIsNotRead() {
        // Given
        val refused = listOf(0, 31, -1, Int.MIN_VALUE, Int.MAX_VALUE)
        val expected = refused.map<Int, Ability.Score?> { null }

        // When
        val actual = refused.map(Ability.Score::parse)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theLowestAndHighestScoresAreRead() {
        // Given
        val read = listOf(1, 30)
        val expected = read

        // When
        val actual = read.map { Ability.Score.parse(it)?.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun askingOutrightForAScoreThatCannotBeFails() {
        // Given
        val expected = "An ability score is 1 to 30, not 31"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Ability.Score.of(31) }.message

        // Then
        assertEquals(expected, actual)
    }
}
