package com.yonatankarp.reroll.importer.page

import kotlin.test.Test
import kotlin.test.assertEquals

// Which letters a pattern under the i flag takes for the same.
class JsRegexCaseTest {
    @Test
    fun `an accented letter is the same as its capital`() {
        // Given
        val expected = true

        // When
        val actual = JsRegex("CAFÉ", "i").regex.matches("café")

        // Then
        assertEquals(expected, actual)
    }

    // The long s and the Kelvin sign have ASCII capitals, and a letter outside ASCII is never one inside it.
    @Test
    fun `a letter outside ascii is not the same as the ascii letter its case maps to`() {
        // Given
        val expected = listOf(false, false, false, false)

        // When
        val actual = listOf(
            JsRegex("ſ", "i").regex.matches("s"),
            JsRegex("s", "i").regex.matches("ſ"),
            JsRegex("k", "i").regex.matches("K"),
            JsRegex("[A-Z]", "i").regex.matches("ı"),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class under the i flag takes the other case of its letters and nothing past them`() {
        // Given
        val expected = listOf(true, false, false)

        // When
        val actual = listOf(
            JsRegex("[a-z]", "i").regex.matches("Q"),
            JsRegex("[a-z]", "i").regex.matches("K"),
            JsRegex("[^a-z]", "i").regex.matches("K"),
        )

        // Then
        assertEquals(expected, actual)
    }
}
