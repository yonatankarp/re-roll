package com.yonatankarp.reroll.run.start

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SeedTest {
    @Test
    fun `an empty seed is refused`() {
        // Given
        val expected = "A seed needs at least one character"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Seed("") }.message

        // Then
        assertEquals(expected, actual)
    }

    // A space, a tab or one letter is a seed like any other, and reads as itself.
    @Test
    fun `a seed of one character is accepted`() {
        // Given
        val expected = listOf(" ", "\t", "w")

        // When
        val actual = expected.map { Seed(it).toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty text names no seed`() {
        // Given
        val expected = null

        // When
        val actual = Seed.parse("")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a text of one character or more names the seed it reads as`() {
        // Given
        val expected = listOf(Seed(" "), Seed("w"), Seed("bot-4"))

        // When
        val actual = listOf(" ", "w", "bot-4").map { Seed.parse(it) }

        // Then
        assertEquals(expected, actual)
    }
}
