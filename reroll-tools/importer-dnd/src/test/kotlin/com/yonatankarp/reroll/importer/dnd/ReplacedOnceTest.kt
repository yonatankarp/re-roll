package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A text replaced once, its dollar patterns read as a page's script reads them.
class ReplacedOnceTest {
    @Test
    fun `the first place found is replaced with the found text before after and a dollar sign where written`() {
        // Given
        val replacements = listOf(
            Triple("xa-b-a", "a", "[$&|$`|$'|$$|$1|$<n>]"),
            Triple("one creature near", "creature near", "beast"),
            Triple("a.b", ".", " $& "),
            Triple("no match", "z", "q"),
            Triple("(x)", "(x)", "$$"),
        )
        val expected = listOf("x[a|x|-b-a|$|$1|$<n>]-b-a", "one beast", "a . b", "no match", "$")

        // When
        val actual = replacements.map { (text, search, replacement) -> text.replacedOnce(search, replacement) }

        // Then
        assertEquals(expected, actual)
    }
}
