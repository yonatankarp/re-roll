package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.reveal
import kotlin.test.Test
import kotlin.test.assertEquals

class EffectsTest {
    // Every list of effects in the TypeScript schemas is min(1): a choice's, a threshold's, a variant option's and
    // an encounter outcome's ("… []" and "no effects" rows of oracle-story.ts, all refused).
    @Test
    fun `needs an effect`() {
        // Given
        val none = emptyList<StoryEffect<Nothing>>()
        val expected = "Something has to happen: no effects given"

        // When
        val actual = refusal { Effects(none) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeps its effects in order when the callers list changes`() {
        // Given
        val first = goto("hall")
        val second = reveal("letter")
        val given = mutableListOf(first, second)
        val effects = Effects(given)
        val expected = listOf(first, second)

        // When
        given.reverse()
        given.clear()
        val actual = effects.all

        // Then
        assertEquals(expected, actual)
    }
}
