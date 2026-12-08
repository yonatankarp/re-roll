package com.yonatankarp.reroll.yaml.adventure

import kotlin.test.Test
import kotlin.test.assertEquals

class TextHashTest {
    // One behaviour over the texts a scene may hold: none at all, spaces of every kind run together and cut from the
    // ends (the no-break space, the line separator and the byte order mark among them), letters beyond ASCII, a
    // character beyond the 16-bit range, and tabs and breaks within.
    @Test
    fun `a text is named by the hash of its words with their spaces run together`() {
        // Given
        val expected = mapOf(
            "" to "bdcb81aee8d83",
            "  a\u00A0b\u2028c\uFEFF  " to "1947db0cf3ba08",
            "Héllo wörld" to "19e73fb26597ed",
            "\uD83D\uDC09 dragon" to "5eb0173982ca",
            "tab\there\nnew line" to "f768475dba20b",
        )

        // When
        val actual = expected.keys.associateWith(::textHash)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a text with more spaces between its words is named as the same text`() {
        // Given
        val expected = textHash("The road is quiet again, for now.")

        // When
        val actual = textHash("  The road is\n  quiet again,\tfor now.\r\n")

        // Then
        assertEquals(expected, actual)
    }
}
