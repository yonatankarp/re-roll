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
}
