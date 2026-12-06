package com.yonatankarp.reroll.dnd.character

import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterProficiencyTest {
    @Test
    fun `the proficiency bonus counts the levels of every class`() {
        // Given: one Fighter level and four Rogue levels make level 5
        val character = theFighterWithRogueLevels(4, listOf(longsword))
        val expected = 3

        // When
        val actual = character.proficiency

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level four the proficiency bonus is still two`() {
        // Given: one Fighter level and three Rogue levels
        val character = theFighterWithRogueLevels(3, listOf(longsword))
        val expected = 2

        // When
        val actual = character.proficiency

        // Then
        assertEquals(expected, actual)
    }
}
