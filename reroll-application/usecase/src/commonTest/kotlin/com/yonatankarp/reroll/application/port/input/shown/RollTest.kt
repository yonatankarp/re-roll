package com.yonatankarp.reroll.application.port.input.shown

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RollTest {
    @Test
    fun `a die set aside with advantage lies beside the d20 that counted`() {
        // Given
        val kept = Roll.Kept(20, 17)
        val expected = Roll.Kept(20, 4)

        // When
        val actual = Roll("Corin Vale", "Perception check", "17 + 3 = 20 vs DC 12", Roll.Outcome.Success, kept, mine = true, setAside = expected).setAside

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die is never set aside where none counted`() {
        // Given
        val expected = "A die set aside lies beside one that counted, of its sides, not beside null"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Roll("Goblin Chief", "Damage taken", "4 piercing", Roll.Outcome.None, setAside = Roll.Kept(20, 4))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die set aside has the sides of the one that counted`() {
        // Given
        val expected = "A die set aside lies beside one that counted, of its sides, not beside Kept(sides=20, face=17)"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Roll("Corin Vale", "Perception check", "17 + 3 = 20 vs DC 12", Roll.Outcome.Success, Roll.Kept(20, 17), setAside = Roll.Kept(6, 4))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
