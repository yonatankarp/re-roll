package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.reveal
import kotlin.test.Test
import kotlin.test.assertEquals

class EffectsTest {
    // Every list of effects holds at least one: a choice's, a threshold's, a variant option's and an encounter
    // outcome's.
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

    @Test
    fun `effects are the same when the same things happen in the same order`() {
        // Given
        val expected = Effects(listOf(reveal("letter"), goto("hall")))

        // When
        val actual = Effects(listOf(reveal("letter"), goto("hall")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `effects differ when something else happens or in another order`() {
        // Given
        val revealThenGo = Effects(listOf(reveal("letter"), goto("hall")))
        val others = mapOf(
            "the other way round" to Effects(listOf(goto("hall"), reveal("letter"))),
            "one thing less" to Effects(listOf(reveal("letter"))),
            "one thing more" to Effects(listOf(reveal("letter"), goto("hall"), goto("hall"))),
            "another secret" to Effects(listOf(reveal("knock"), goto("hall"))),
        )
        val expected = others.mapValues { false }

        // When
        val actual = others.mapValues { (_, other) -> other == revealThenGo }

        // Then
        assertEquals(expected, actual)
    }
}
