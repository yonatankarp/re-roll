package com.yonatankarp.reroll.ui.update

import kotlin.test.Test
import kotlin.test.assertEquals

// An installer's size told in megabytes, a million bytes each, to the nearest.
class MegabytesTest {
    @Test
    fun `an installer's size is told to the nearest megabyte and never as none`() {
        // Given
        val sizes = listOf(
            // bytes to megabytes
            0L to 1L,
            1L to 1L,
            1_499_999L to 1L,
            1_500_000L to 2L,
            70_000_000L to 70L,
            70_499_999L to 70L,
        )
        val expected = sizes.map { it.second }

        // When
        val actual = sizes.map { megabytes(it.first) }

        // Then
        assertEquals(expected, actual)
    }
}
