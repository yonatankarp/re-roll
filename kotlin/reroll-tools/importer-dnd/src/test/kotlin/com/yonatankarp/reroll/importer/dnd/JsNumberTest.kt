package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A number printed in a stat block, read as a page's script reads it.
class JsNumberTest {
    @Test
    fun `decimals radix integers and infinity read as numbers and anything else as not a number`() {
        // Given
        val printed = listOf(
            "", " 12 ", "+5", "-3.5", ".5", "5.", "1e3", "0x10", "0X1f", "0b101", "0o17", "0xZ", "-0x10",
            "Infinity", "-Infinity", "+Infinity", "infinity", "1d", "1f", "12abc", " 7 ",
        )
        val nan = Double.NaN
        val infinite = Double.POSITIVE_INFINITY
        val expected = listOf(
            0.0, 12.0, 5.0, -3.5, 0.5, 5.0, 1000.0, 16.0, 31.0, 5.0, 15.0, nan, nan,
            infinite, -infinite, infinite, nan, nan, nan, nan, 7.0,
        )

        // When
        val actual = printed.map(::jsNumber)

        // Then
        assertEquals(expected, actual)
    }
}
