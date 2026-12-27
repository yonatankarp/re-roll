package com.yonatankarp.reroll.importer.page

import kotlin.test.Test
import kotlin.test.assertEquals

// Shapes the flavour and Java's matcher read apart, refused rather than read another way: a count of two or more over
// a part that can match nothing (Java does not backtrack into an earlier empty repetition), a back reference to a
// repeated group or from inside its own group (the flavour clears a repeated group's capture and reverts one left
// behind), a capture inside a negative lookaround or a lookbehind (one from a failed attempt leaks in Java, and the
// flavour reads a lookbehind right to left, greedily), and a lookbehind of no bound.
class JsRegexDivergenceTest {
    private fun refused(patterns: List<String>) = patterns.map { pattern -> runCatching { JsRegex(pattern) }.isFailure }

    @Test
    fun `a count of two or more over a part that can match nothing is refused and one of none or one is not`() {
        // Given
        val patterns = listOf("(?:(?<!a)a*){2}", "(?:\\B^[^a]{1,2}|^){2}", "(?:a?){3}", "(?:a?){0}", "(?:a?){1}")
        val expected = listOf(true, true, true, false, false)

        // When
        val actual = refused(patterns)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a back reference to a repeated group or from inside its own group is refused`() {
        // Given
        val patterns = listOf("(b)*\\1", "(a\\1)+", "(b)?\\1", "(?:(b)c)+\\1", "(?<n>b)*\\k<n>", "(a)\\1", "(a)+x", "<(ol|ul)>[^<]*</\\1>")
        val expected = listOf(true, true, true, true, true, false, false, false)

        // When
        val actual = refused(patterns)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a capture inside a negative lookaround or a lookbehind is refused and inside a lookahead is not`() {
        // Given
        val patterns = listOf("(?!(b))a", "(?!a|(b))", "(?<=(a)?)b", "(?<=(a+))b", "(?<!(a))b", "(?=(a))a", "(?<=a)b", "(?<!a)b")
        val expected = listOf(true, true, true, true, true, false, false, false)

        // When
        val actual = refused(patterns)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lookbehind of no bound is refused and a bounded one is not`() {
        // Given
        val patterns = listOf("(?<=(?:a\\s)?\\s*)b", "(?<=a+)b", "(?<!a{2,})b", "(?<=a?)b", "(?<=a{1,3})b", "(?<=\\.)\\s+")
        val expected = listOf(true, true, true, false, false, false)

        // When
        val actual = refused(patterns)

        // Then
        assertEquals(expected, actual)
    }
}
