package com.yonatankarp.reroll.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class RandomSeedsTest {
    @Test
    fun `a seed is eight characters a player can read out`() {
        // Given
        val expected = true

        // When
        val actual = RandomSeeds.next().toString().matches(Regex("[0-9a-f]{8}"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each run is started from a seed of its own`() {
        // Given
        val expected = RandomSeeds.next()

        // When
        val actual = RandomSeeds.next()

        // Then
        assertNotEquals(expected, actual)
    }
}
