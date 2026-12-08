package com.yonatankarp.reroll.dnd.feature

import kotlin.test.Test
import kotlin.test.assertEquals

class PoolTest {
    @Test
    fun `a pool has a name`() {
        // Given
        val expected = null

        // When
        val actual = Pool.parse(" ")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pool is named as given`() {
        // Given
        val expected = "second-wind"

        // When
        val actual = Pool.of("second-wind").name

        // Then
        assertEquals(expected, actual)
    }
}
