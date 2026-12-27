package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The parsers' kit over a page made up for the tests: its headings, bodies, stat blocks, tables, text and names.
class BookKitTest {
    private val pages = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/pages")

    private fun quoted(text: String?) = if (text == null) "null" else jsonText(Value.Text(text))

    private fun list(items: List<String?>) = items.joinToString(",", "[", "]") { quoted(it) }

    // A heading in a table's caption is none; stat blocks of every marking but the example and a frame with no title,
    // closed by depth; a creature whose numbers are the caster's; a row's header and data cells alike; art left out.
    @Test
    fun `the kit reads a page as the parsers need it`() {
        // Given
        val html = pages.resolve("hollow-menagerie.html").readText()
        val expected = pages.resolve("hollow-menagerie.kit.txt").readText()

        // When
        val headings = headingsIn(html)
        val ids = listOf("srd52:class/wizard", "phb:class/wizard", "phb:subclass/wizard-evoker")
        val lines = headings.map { "heading ${it.tag} ${quoted(it.id)} ${quoted(it.title)} ${quoted(it.attributes)} ${it.start} ${it.end}" } +
            headings.map { h -> "under ${quoted(h.title)}: ${list(headingsUnder(headings, h).map { it.title })}" } +
            headings.map { h -> "body ${quoted(h.title)}: ${quoted(plainText(bodyOf(html, headings, h)))}" } +
            "body to any heading: ${quoted(plainText(bodyOf(html, headings, headings[1]) { true }))}" +
            statBlocksIn(html).map { "statblock ${quoted(blockText(it))} caster=${dependsOnCaster(blockText(it).split("\n"))}" } +
            tablesIn(html).map { t -> "table ${quoted(captionOf(t))} ${rowsOf(t).joinToString(",", "[", "]") { row -> list(row.map(::plainText)) }}" } +
            "text ${quoted(blockText(html))}" +
            "abilities ${list(abilitiesIn(plainText(html)))}" +
            "known ${list(listOf(knownId(ids, "class", "wizard"), knownId(ids, "subclass", "wizard-evoker"), knownId(ids, "class", "bard")))}" +
            "camel ${list(listOf("Hit Points", "  armor-class  ", "LEGENDARY actions!", "x", "").map(::camelCase))}"
        val actual = lines.joinToString("\n") + "\n"

        // Then
        assertEquals(expected, actual)
    }
}
