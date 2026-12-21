package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.ui.fixtures.theNameAsked
import kotlin.test.Test
import kotlin.test.assertEquals

// How much of a name typed the field keeps, as the step asking the goblin ambush's wizard's name allows it: 40 units
// as the answer counts them, an emoji two of them, and never one cut in half.
class NameLengthTest {
    private val asked = requireNotNull(theNameAsked().name).text

    private val grin = "😀"

    @Test
    fun `an emoji that would straddle the limit is left out whole, and the answer takes what is kept`() {
        // Given
        val letters = "B".repeat(asked.maxLength - 1)
        val expected = letters to true

        // When
        val kept = asked.cut(letters + grin)
        val actual = kept to asked.takes(kept)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an emoji that ends exactly at the limit is kept whole, and the answer takes it`() {
        // Given
        val name = "B".repeat(asked.maxLength - 2) + grin
        val expected = name to true

        // When
        val kept = asked.cut(name + "B")
        val actual = kept to asked.takes(kept)

        // Then
        assertEquals(expected, actual)
    }
}
