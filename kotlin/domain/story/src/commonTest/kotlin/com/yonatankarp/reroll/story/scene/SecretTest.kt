package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.clue
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.secret
import com.yonatankarp.reroll.story.fixtures.secretId
import kotlin.test.Test
import kotlin.test.assertEquals

class SecretTest {
    // SecretSchema: clues is min(2), counted as written, so two clues in one scene are two, and so is one clue
    // written twice ("secret clues" rows of oracle-story.ts; tests/loader.test.ts "requires secrets to have at least
    // two clues").
    @Test
    fun `needs two clues`() {
        // Given
        val expected = mapOf(
            emptyList<String>() to "Secret letter needs at least two clues",
            listOf("hall") to "Secret letter needs at least two clues",
            listOf("hall", "attic") to null,
            listOf("hall", "hall") to null,
            listOf("hall", "attic", "hall") to null,
        )
        val once = clue("hall", "Ash in the grate")
        val expectedSameClueTwice: String? = null

        // When
        val actual = expected.keys.associateWith { scenes -> refusal { secret("letter", *scenes.toTypedArray()) } }
        val actualSameClueTwice = refusal { Secret(secretId("letter"), listOf(once, once)) }

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedSameClueTwice, actualSameClueTwice)
    }

    @Test
    fun `keeps its clues when the callers list changes`() {
        // Given
        val first = clue("hall", "Ash in the grate")
        val second = clue("attic", "A page under the bed")
        val clues = mutableListOf(first, second)
        val secret = Secret(secretId("letter"), clues)
        // A clue is equal only to itself, so these are the very clues given, in the order given.
        val expected = listOf(first, second)

        // When
        clues.reverse()
        clues.removeLast()
        val actual = secret.clues

        // Then
        assertEquals(expected, actual)
    }
}
