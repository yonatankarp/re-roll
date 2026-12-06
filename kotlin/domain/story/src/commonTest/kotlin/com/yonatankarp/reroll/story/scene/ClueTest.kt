package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.clue
import com.yonatankarp.reroll.story.fixtures.refusal
import kotlin.test.Test
import kotlin.test.assertEquals

class ClueTest {
    // SecretSchema in engine/story/adventure.ts: a clue's text is `z.string().min(1)`, which counts characters, so
    // a blank one passes ("clue text" rows of oracle-story7.ts).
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
