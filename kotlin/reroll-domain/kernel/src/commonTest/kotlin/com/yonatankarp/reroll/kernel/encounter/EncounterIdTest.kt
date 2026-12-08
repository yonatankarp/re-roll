package com.yonatankarp.reroll.kernel.encounter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EncounterIdTest {
    // Rule: other values refer to this one by its text, so text nobody could see or type is refused.
    @Test
    fun `cannot be blank`() {
        // Given
        val blank = listOf("", " ", "\t\n")
        val expected = blank.associateWith { "An encounter id can't be blank" }

        // When
        val actual = blank.associateWith { text ->
            assertFailsWith<IllegalArgumentException> { Encounter.Id(text) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
