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
}
