package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.clue
import com.yonatankarp.reroll.story.fixtures.refusal
import kotlin.test.Test
import kotlin.test.assertEquals

class ClueTest {
    // A clue's text has at least one character, so a blank one passes.
    @Test
    fun `a clue says something`() {
        // Given
        val expected = mapOf("" to "A clue in hall needs a text", " " to null, "Ash" to null)

        // When
        val actual = expected.keys.associateWith { text -> refusal { clue("hall", text) } }

        // Then
        assertEquals(expected, actual)
    }
}
