package com.yonatankarp.reroll.story.scene

import kotlin.test.Test
import kotlin.test.assertEquals

class ChoiceIdTest {
    // ChoiceIdSchema, from the "choiceId" rows of oracle-story.ts: digits at one end only are fine, digits alone are
    // a choice's place.
    @Test
    fun `a choice id is a slug that is not a number`() {
        // Given
        val expected = mapOf(
            "a1" to true, "1a" to true, "1-" to true, "0x" to true, "go-north" to true, "a9" to true,
            "1" to false, "007" to false, "0" to false, "42" to false, "9" to false, "19" to false,
            // Too long for an Int or a Long, and a number all the same; one letter makes it a name.
            "12345678901234567890" to false, "1234567890123456789a" to true,
            "" to false, "-1" to false, "Go" to false, "1 " to false, "1.5" to false,
        )

        // When
        val actual = expected.keys.associateWith { Choice.Id.parse(it) != null }

        // Then
        assertEquals(expected, actual)
    }
}
