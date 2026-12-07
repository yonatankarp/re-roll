package com.yonatankarp.reroll.application.port.input.play

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SavedTextTest {
    @Test
    fun `two saved texts that say the same are equal`() {
        // Given
        val expected = SavedText("a run on the stairs")

        // When
        val actual = SavedText(StringBuilder("a run on ").append("the stairs").toString())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a saved text differs from one that says something else`() {
        // Given
        val expected = SavedText("a run on the stairs")

        // When
        val actual = SavedText("a run on the shore")

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a saved text reads as the text it was made of`() {
        // Given
        val expected = "a run on the stairs"

        // When
        val actual = SavedText("a run on the stairs").text

        // Then
        assertEquals(expected, actual)
    }
}
