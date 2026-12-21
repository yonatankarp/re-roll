package com.yonatankarp.reroll.importer.page

import kotlin.test.Test
import kotlin.test.assertEquals

// The flavour refuses to repeat a group past its least count where the repetition matches nothing (ECMAScript's
// empty check): it then takes another way through the group that matches something, or none of it. Java takes the
// empty repetition, so the two read such a pattern apart; a repeated atom that can match nothing is refused, and one
// that must match something, or one counted exactly once or not at all, reads alike in both.
class JsRegexEmptyCheckTest {
    private fun refused(patterns: List<String>) = patterns.map { pattern -> runCatching { JsRegex(pattern) }.isFailure }

    @Test
    fun `a repeated group whose body can match nothing is refused`() {
        // Given
        val patterns = listOf("(?:,?[^.]*?)?x", "(?:a*)+", "(?:a|)*", "(?:a?|b)+", "(?:)?", "(?:a?b?){1,3}", "(?:a?)?", "(a?)?", "(?:(?:a?)b?)*", "(?:a{0,2}){1,}")
        val expected = patterns.map { true }

        // When
        val actual = refused(patterns)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a repeated atom that matches nothing is refused`() {
        // Given
        val patterns = listOf("(?=a)?", "(?!a)*", "\\b*", "\\B+", "^?", "$*", "(a)\\1?")
        val expected = patterns.map { true }

        // When
        val actual = refused(patterns)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a repeated group that must match something or a count of none or one is not refused`() {
        // Given
        val patterns = listOf(
            "(?:ab)?", "(?:a?b)*", "(?:a|b)+", "(?:a?){1}", "a?", "[^.]*", "(?:x[^.]*?)?", "(?:,[^.]*?|[^.]+?)?", "(?:a+)?",
            "(?:(?:ab)?c)?", "(?<=a)b", "(?:\\d+)?", "(?<name>a)?", "a{0,2}", "(?:a?b|c)+", "\\{?", "x{,2}?",
        )
        val expected = patterns.map { false }

        // When
        val actual = refused(patterns)

        // Then
        assertEquals(expected, actual)
    }
}
