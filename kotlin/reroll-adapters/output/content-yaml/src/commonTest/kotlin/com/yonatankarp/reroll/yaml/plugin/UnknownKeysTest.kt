package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A rule system's decoder tells the keys an item may not have as one problem, in the order they are written.
class UnknownKeysTest {
    @Test
    fun `keys a map may not have are told in the order written whatever the callers list becomes`() {
        // Given
        val written = mutableListOf("zeta", "alpha")
        val unknown = Problem.UnknownKeys(written)
        val expected = "Unrecognized keys: \"zeta\", \"alpha\""

        // When
        written.clear()
        val actual = unknown.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map is not told it has keys it may not have when it has none`() {
        // Given
        val expected = "A map has a key it may not have, or nothing is wrong with its keys"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Problem.UnknownKeys(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two tellings of the same keys are the same problem and of other keys another`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(
            Problem.UnknownKeys(listOf("zeta", "alpha")) == Problem.UnknownKeys(listOf("zeta", "alpha")),
            Problem.UnknownKeys(listOf("zeta", "alpha")) == Problem.UnknownKeys(listOf("alpha", "zeta")),
        )

        // Then
        assertEquals(expected, actual)
    }
}
