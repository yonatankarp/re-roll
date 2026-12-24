package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonLine
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// Every invented page's spell text and feats, as they were read before 2014 spell lists and plain feat increases were:
// reading those leaves the pages that print neither as they were.
class FixturePagesUnchangedTest {
    private val pages = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/pages")

    @Test
    fun `the fixture pages' spell text and feats read as before`() {
        // Given
        val expected = pages.resolve("unchanged-spells-and-feats.txt").readText()

        // When
        val actual = readPages()

        // Then
        assertEquals(expected, actual)
    }

    private fun readPages(): String = pages.listFiles().orEmpty().filter { it.name.endsWith(".html") }.sortedBy { it.name }.joinToString("") { page ->
        val html = page.readText()
        // A page made to test a broken entity stops a read; which it stops, and how, is part of what stays.
        val spells = runCatching { spellTextFromHtml(html) }.getOrElse { "refused: ${it.message}" }
        val feats = runCatching { parseFeatsFromHtml(html, "fixture").joinToString("") { "${jsonLine(it.entry)} ${it.notes}\n" } }
            .getOrElse { "refused: ${it.message}\n" }
        "== ${page.name}\n$spells\n-- feats\n$feats"
    }
}
