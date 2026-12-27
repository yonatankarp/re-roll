package com.yonatankarp.reroll.blackbox

import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The corpus read into its cases: each with its start and how it is answered, a case answered both ways or neither
// refused, and a corpus under another contract refused.
class CorpusTest {
    private fun aCorpus(contract: String = CONTRACT, answered: String = """"commands": [1, "Take the road"]""") =
        """{"contract": "$contract", "cases": [{"pack": "d6", "adventure": "lands", "name": "road", "milestone": "A",
            "purpose": "Down the road.", "seed": "gate-1", "settings": {"difficulty": "hard"}, $answered}]}"""

    @Test
    fun `a case is read with its start and its settings`() {
        // Given
        val expected = listOf("d6/lands/road.json", "A", "Down the road.", "gate-1", mapOf("difficulty" to "hard"))

        // When
        val actual = corpusOf(aCorpus()).single().let { listOf(it.path, it.milestone, it.purpose, it.seed, it.settings) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a case answered by commands keeps each as written`() {
        // Given
        val expected = listOf(JsonPrimitive(1), JsonPrimitive("Take the road"))

        // When
        val actual = (corpusOf(aCorpus()).single().answered as? ListedCase.Answered.Written)?.commands

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a case answered by the bot is read as smart or not`() {
        // Given
        val expected = ListedCase.Answered.ByTheBot(smart = true)

        // When
        val actual = corpusOf(aCorpus(answered = """"bot": {"smart": true}""")).single().answered

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a case answered both by commands and by the bot is refused`() {
        // Given
        val expected = true

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            corpusOf(aCorpus(answered = """"commands": [1], "bot": {"smart": false}"""))
        }.message.orEmpty().startsWith("road is answered by its commands or by the bot")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a corpus under another contract is refused`() {
        // Given
        val expected = "The corpus is written under blackbox/2, not blackbox/1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { corpusOf(aCorpus(contract = "blackbox/2")) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a recorded case tells the commit it was recorded at`() {
        // Given
        val expected = "abc123"

        // When
        val actual = stampOf("""{"contract": "blackbox/1", "recordedAt": "abc123", "steps": []}""")

        // Then
        assertEquals(expected, actual)
    }
}
