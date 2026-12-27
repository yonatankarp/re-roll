package com.yonatankarp.reroll.importer.page

import kotlin.test.Test
import kotlin.test.assertEquals

// Character references in a page's text.
class EntitiesTest {
    // Hexadecimal in either case, past the BMP and a lone surrogate; a name in any case; no semicolon, a number past
    // Unicode, nothing named and digits in a name stay as written.
    @Test
    fun `references that name a character are read and the rest stay`() {
        // Given
        val text = "&#X41;&#x1F409;&#xD800;&AMP;&Nbsp;&#65&#99999999999999999999;&;&a1;"
        val expected = "A🐉\uD800& &#65&#99999999999999999999;&;&a1;"

        // When
        val actual = decodeEntities(text)

        // Then
        assertEquals(expected, actual)
    }
}
