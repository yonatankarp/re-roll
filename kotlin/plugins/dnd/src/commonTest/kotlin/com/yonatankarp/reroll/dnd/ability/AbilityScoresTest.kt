package com.yonatankarp.reroll.dnd.ability

import kotlin.test.Test
import kotlin.test.assertEquals

class AbilityScoresTest {
    @Test
    fun eachAbilityGivesItsOwnScore() {
        // Given
        val scores = abilityScores(
            strength = 8, dexterity = 9, constitution = 11, intelligence = 12, wisdom = 13, charisma = 14,
        )
        val expected = mapOf(
            Ability.Strength to 8,
            Ability.Dexterity to 9,
            Ability.Constitution to 11,
            Ability.Intelligence to 12,
            Ability.Wisdom to 13,
            Ability.Charisma to 14,
        )

        // When
        val actual = Ability.entries.associateWith { scores[it].value }

        // Then
        assertEquals(expected, actual)
    }

    // Expected values are the TypeScript game's: scratchpad oracle-dnd-d1.ts (bestMentalAbility), where the other
    // three abilities are 30 as here, so a best that looked at them would name one of them.
    @Test
    fun theBestMentalAbilityIsTheHighestAndOfEqualsTheFirstListed() {
        // Given
        class Row(val intelligence: Int, val wisdom: Int, val charisma: Int, val expected: Ability)
        val table = listOf(
            Row(10, 10, 10, Ability.Intelligence),
            Row(10, 12, 12, Ability.Wisdom),
            Row(12, 10, 12, Ability.Intelligence),
            Row(12, 12, 10, Ability.Intelligence),
            Row(8, 9, 10, Ability.Charisma),
            Row(10, 9, 8, Ability.Intelligence),
            Row(9, 10, 8, Ability.Wisdom),
            Row(15, 15, 16, Ability.Charisma),
            Row(16, 15, 16, Ability.Intelligence),
            Row(1, 1, 30, Ability.Charisma),
            Row(30, 1, 1, Ability.Intelligence),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            abilityScores(
                strength = 30, dexterity = 30, constitution = 30,
                intelligence = row.intelligence, wisdom = row.wisdom, charisma = row.charisma,
            ).bestMental()
        }

        // Then
        assertEquals(expected, actual)
    }
}
