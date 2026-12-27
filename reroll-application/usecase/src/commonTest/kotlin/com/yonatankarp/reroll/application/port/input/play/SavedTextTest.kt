package com.yonatankarp.reroll.application.port.input.play

import kotlin.test.Test
import kotlin.test.assertEquals

class SavedTextTest {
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
