package com.yonatankarp.reroll.importer.page

import kotlin.test.Test
import kotlin.test.assertEquals

// What a pattern takes for a space and for the end of a line in a book's text.
class JsRegexLinesTest {
    @Test
    fun `a space escape takes the no-break space and the em space`() {
        // Given
        val spaces = JsRegex("""\s+""", "g")
        val expected = "Ten feet and more"

        // When
        val actual = spaces.replace("Ten feet and more", " ")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a space escape does not take the next line character`() {
        // Given
        val spaced = JsRegex("""a\sb""")
        val expected = false

        // When
        val actual = spaced.regex.containsMatchIn("a\u0085b")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a space escape in a class takes the no-break space beside the class's own members`() {
        // Given
        val separators = JsRegex("""[\s,]+""", "g")
        val expected = "a|b|c"

        // When
        val actual = separators.replace("a ,b, c", "|")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a negated space escape in a class leaves the no-break space alone`() {
        // Given
        val letters = JsRegex("""[^\s]""", "g")
        val expected = "x\u00A0x x"

        // When
        val actual = letters.replace("a b c", "x")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any character takes the next line character but not a line or paragraph separator or a carriage return`() {
        // Given
        val expected = listOf(true, false, false, false)

        // When
        val actual = listOf("a\u0085b", "a\u2028b", "a\u2029b", "a\rb").map { JsRegex("a.b").regex.matches(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any character under the s flag takes a line break`() {
        // Given
        val expected = true

        // When
        val actual = JsRegex("a.b", "s").regex.matches("a\nb")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the end of the text is not before a last line break`() {
        // Given
        val expected = false

        // When
        val actual = JsRegex("claw$").regex.containsMatchIn("claw\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `under the m flag each line has its start and its end`() {
        // Given
        val starts = JsRegex("""^\w""", "gm")
        val ends = JsRegex("""\w$""", "gm")
        val expected = listOf("-ite\n-law\n-ail", "bit!\ncla!")

        // When
        val actual = listOf(starts.replace("bite\nclaw\ntail", "-"), ends.replace("bite\nclaw", "!"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a space escape takes the byte order mark`() {
        // Given
        val expected = true

        // When
        val actual = JsRegex("""\s""").test("\uFEFF")

        // Then
        assertEquals(expected, actual)
    }
}
