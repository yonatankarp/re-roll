package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.narration.normalisedText
import com.yonatankarp.reroll.tools.narration.phonemes
import com.yonatankarp.reroll.tools.narration.sentences
import com.yonatankarp.reroll.yaml.document.documentOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// What kokoro-js 1.2.1, the TypeScript narrator's library, made of each text in narration/kokoro-js-1.2.1.jsonl:
// its sentences (TextSplitterStream) and the text it hands espeak-ng (its normalize_text), the latter read by
// running kokoro-js with a stand-in espeak that gave each piece back hex-encoded.
class KokoroTextTest {
    private class Case(val text: String, val normalised: String, val sentences: List<String>)

    private val cases = javaClass.getResource("/narration/kokoro-js-1.2.1.jsonl")!!.readText().lines().filter { it.isNotBlank() }.map {
        val case = documentOf(it) as Map<*, *>
        Case(case["text"] as String, case["normalised"] as String, (case["sentences"] as List<*>).map { s -> s as String })
    }

    @Test
    fun `sentences end where kokoro-js ends them`() {
        assertTrue(cases.size >= 10)
        for (case in cases) assertEquals(case.sentences, sentences(case.text), case.text)
    }

    @Test
    fun `titles, times, years, money and initials are said as kokoro-js says them`() {
        for (case in cases) assertEquals(case.normalised, normalisedText(case.text), case.text)
    }

    @Test
    fun `espeak-ng is handed the normalised words between the punctuation`() {
        val asked = mutableListOf<String>()

        phonemes("Mr. Smith (aged 30) paid $5.", american = false) { words, language -> asked += "$language:$words"; "x" }

        assertEquals(listOf("en:Mister Smith", "en:aged 30", "en:paid 5 dollars"), asked)
    }
}
