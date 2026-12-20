package com.yonatankarp.reroll.importer.page

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The pattern syntax read where the two flavours part.
class JsRegexSyntaxTest {
    @Test
    fun `a brace that starts no count is itself`() {
        // Given
        val expected = listOf(true, true, true, true)

        // When
        val actual = listOf("a{b" to "a{b", "a{2}" to "aa", "a{,2}" to "a{,2}", "a}" to "a}")
            .map { (pattern, text) -> JsRegex(pattern).regex.matches(text) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty class matches nothing and its negation anything`() {
        // Given
        val expected = listOf(false, true)

        // When
        val actual = listOf(JsRegex("x[]").regex.matches("x"), JsRegex("x[^]").regex.matches("x\n"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the v escape is the vertical tab alone`() {
        // Given
        val expected = listOf(true, false, false)

        // When
        val actual = listOf(
            JsRegex("""\v""").regex.matches("\u000B"),
            JsRegex("""[\v]""").regex.matches("v"),
            JsRegex("""\v""").regex.matches("\n"),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an accented letter is no word character beside a word boundary`() {
        // Given
        val expected = "|afé |u |ait"

        // When
        val actual = JsRegex("""\b\w""", "g").replace("café au lait", "|")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dash after a class escape in a class is itself`() {
        // Given
        val expected = "a#b"

        // When
        val actual = JsRegex("""[\d-x]""", "g").replace("a-b", "#")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flag not read here is refused`() {
        // Given
        val expected = "Unsupported flags: gy"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { JsRegex("a", "gy") }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a back reference under the i flag is refused`() {
        // Given
        val expected = """A back reference under the i flag: (a)\1"""

        // When
        val actual = assertFailsWith<IllegalArgumentException> { JsRegex("""(a)\1""", "i") }.message

        // Then
        assertEquals(expected, actual)
    }

    // Each repetition clears the groups inside it in the flavour, which Java's matcher cannot; a group that repeats
    // at most once, or a capture that repeats itself, reads alike in both.
    @Test
    fun `a capture inside a group that may repeat is refused and one that repeats at most once is not`() {
        // Given
        val expected = listOf(true, true, true, false, false, false)

        // When
        val actual = listOf("""(?:(a)|b)+\1""", "(?:(a)|b)*", "(?:x(a)){2,3}", "(?:x(a))?", "(?:x(a)){1}", "(a)+").map { pattern ->
            runCatching { JsRegex(pattern) }.isFailure
        }

        // Then
        assertEquals(expected, actual)
    }
}
