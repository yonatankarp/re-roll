package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.narration.normalisedText
import com.yonatankarp.reroll.tools.narration.phonemes
import com.yonatankarp.reroll.tools.narration.sentences
import com.yonatankarp.reroll.yaml.document.documentOf
import kotlin.test.Test
import kotlin.test.assertEquals

// What kokoro-js 1.2.1 made of each text in narration/kokoro-js-1.2.1.jsonl:
// its sentences (TextSplitterStream) and the text it hands espeak-ng (its normalize_text), the latter read by
// running kokoro-js with a stand-in espeak that gave each piece back hex-encoded.
class KokoroTextTest {
    private class Case(val text: String, val normalised: String, val sentences: List<String>)

    private val cases = javaClass.getResource("/narration/kokoro-js-1.2.1.jsonl")!!.readText().lines().filter { it.isNotBlank() }.map {
        val case = documentOf(it) as Map<*, *>
        Case(case["text"] as String, case["normalised"] as String, (case["sentences"] as List<*>).map { s -> s as String })
    }

    // The table's sixteen texts, so a file read short cannot pass.
    private val casesInTheTable = 16

    @Test
    fun `sentences end where kokoro-js ends them`() {
        // Given
        val expected = cases.associate { it.text to it.sentences }

        // When
        val actual = cases.associate { it.text to sentences(it.text) }

        // Then
        assertEquals(casesInTheTable, actual.size)
        assertEquals(expected, actual)
    }

    @Test
    fun `titles, times, years, money and initials are said as kokoro-js says them`() {
        // Given
        val expected = cases.associate { it.text to it.normalised }

        // When
        val actual = cases.associate { it.text to normalisedText(it.text) }

        // Then
        assertEquals(casesInTheTable, actual.size)
        assertEquals(expected, actual)
    }

    @Test
    fun `espeak-ng is handed the normalised words between the punctuation`() {
        // Given
        val text = "Mr. Smith (aged 30) paid $5."
        val expected = listOf("en:Mister Smith", "en:aged 30", "en:paid 5 dollars")
        val actual = mutableListOf<String>()

        // When
        phonemes(text, american = false) { words, language ->
            actual += "$language:$words"
            "x"
        }

        // Then
        assertEquals(expected, actual)
    }
}
