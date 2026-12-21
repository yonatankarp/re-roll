package com.yonatankarp.reroll.fidelity

import kotlin.test.Test
import kotlin.test.assertEquals

// Text written as a JSON string.
class QuotedTest {
    @Test
    fun `a control with no short form and a surrogate with no partner are written as their codes and a pair as it is`() {
        // Given
        val text = "a\u0001b\uD800c\uDC00d😀"
        val expected = "\"a\\u0001b\\ud800c\\udc00d😀\""

        // When
        val actual = quoted(text)

        // Then
        assertEquals(expected, actual)
    }
}
