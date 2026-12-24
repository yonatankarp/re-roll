package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readJsonValue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The shapes a book page prints a spell's text in, read as the plain text spells are split from.
class SpellPageShapesTest {
    private val repository = File(System.getProperty("reroll.repository"), "kotlin/testing/importer")
    private val pages = repository.resolve("pages")

    private fun spellTextOf(page: String): String = spellTextFromHtml(pages.resolve("$page.html").readText())

    private fun printedTextOf(page: String): String = pages.resolve("$page.spells.txt").readText()

    // A 2024 spell's table and a 2014 spell's: cells printed with nothing between them, with a space between them, a
    // bold cell and an empty last cell.
    @Test
    fun `a table's cells keep a space between them`() {
        // Given
        val expected = printedTextOf("tallow-almanac")

        // When
        val actual = spellTextOf("tallow-almanac")

        // Then
        assertEquals(expected, actual)
    }

    // The next chapter opens with prose and a lower heading, no heading as high as the spell's; a spell whose heading
    // and block share a part of their own still runs on past it, and a stat block's title inside the spell is kept.
    @Test
    fun `a chapter's last spell stops at the chapter's end`() {
        // Given
        val expected = printedTextOf("wax-chapters")

        // When
        val actual = spellTextOf("wax-chapters")

        // Then
        assertEquals(expected, actual)
    }

    // The closing words loose after a 2024 spell's list and a 2014 spell's table, and only spaces after an ordered list.
    @Test
    fun `a spell's last sentence after a list or a table is kept`() {
        // Given
        val expected = printedTextOf("ember-litany")

        // When
        val actual = spellTextOf("ember-litany")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fixture pages printed before read as they did`() {
        // Given
        val recorded = readJsonValue(repository.resolve("spells/page-texts.json").readText()) as Value.Mapping
        val expected = jsonText(recorded)

        // When
        val actual = jsonText(
            Value.Mapping(
                recorded.entries.map { (page, _) ->
                    val folder = if (page.endsWith(".rebuilt.html")) repository.resolve("library") else pages
                    page to Value.Text(spellTextFromHtml(folder.resolve(page).readText()))
                },
            ),
        )

        // Then
        assertEquals(expected, actual)
    }
}
