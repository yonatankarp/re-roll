package com.yonatankarp.reroll.kernel.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// A text's hash, by which a text unchanged since it was last hashed is told.
class TextHashTest {
    // Each row is a text whose hash has a word with its top bit set or a word under eight digits, so a word printed
    // signed or unpadded shows; the no-break space and the surrogate pair are hashed by their UTF-16 units.
    @Test
    fun `a text hashes to its four words in hexadecimal`() {
        // Given
        val expected = listOf(
            "" to "027ae52ecfc796215593990d4b41437c",
            "A goblin lurks." to "97dd519deb544d9ab42b686d2adec6a4",
            "Ten feet" to "bf7ea2111425084d992c01d53c1b8841",
            "Dragon 🐉 hoard" to "c1352825873d148ff20f11e7c4c1de87",
        )

        // When
        val actual = expected.map { (text, _) -> text to hashText(text) }

        // Then
        assertEquals(expected, actual)
    }
}
