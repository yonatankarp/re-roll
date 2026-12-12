package com.yonatankarp.reroll.ui.board

import kotlin.test.Test
import kotlin.test.assertEquals

// What a token with no picture shows in its place: its fighter's initials.
class TokenTest {
    @Test
    fun `a token with no picture shows the first letters of its fighters first two names`() {
        // Given
        val expected = "CV"

        // When
        val actual = initials("Corin Vale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin numbered in a warband keeps its number on its token`() {
        // Given
        val expected = "G1"

        // When
        val actual = initials("Goblin 1")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name of more than two words gives only the first two initials`() {
        // Given
        val expected = "GW"

        // When
        val actual = initials("goblin warrior three")

        // Then
        assertEquals(expected, actual)
    }
}
