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

    @Test
    fun `a roll comes to its die and what was added to it`() {
        // Given
        val expected = 19

        // When
        val actual = Roll("Corin Vale", "Throw Dagger → Goblin Chief", "13 + 6 = 19 vs AC 17", Roll.Outcome.Hit, Roll.Kept(20, 13), bonus = 6).total

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll that tells nothing added tells no total`() {
        // Given
        val expected: Int? = null

        // When
        val actual = Roll("Corin Vale", "Perception check", "17 + 3 = 20 vs DC 12", Roll.Outcome.Success, Roll.Kept(20, 17)).total

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is added where no die counted`() {
        // Given
        val expected = "Only a die that counted has a bonus added to it"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Roll("Goblin Chief", "Damage taken", "4 piercing", Roll.Outcome.None, bonus = 2)
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
