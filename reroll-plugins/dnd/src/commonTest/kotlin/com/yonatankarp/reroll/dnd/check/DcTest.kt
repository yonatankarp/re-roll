package com.yonatankarp.reroll.dnd.check

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DcTest {
    @Test
    fun `a DC is 1 or more`() {
        // Given
        val values = listOf(Int.MIN_VALUE, -3, 0, 1, 12, Int.MAX_VALUE)
        val expected = listOf(null, null, null, 1, 12, Int.MAX_VALUE)

        // When
        val actual = values.map { Dc.parse(it)?.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a DC written below 1 in code is refused`() {
        // Given
        val expected = "A DC is 1 or more, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Dc.of(0) }.message

        // Then
        assertEquals(expected, actual)
    }
}
