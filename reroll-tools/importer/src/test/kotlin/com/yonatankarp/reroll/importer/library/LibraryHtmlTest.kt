package com.yonatankarp.reroll.importer.library

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's page made again from its library, for a book whose saved page is gone.
class LibraryHtmlTest {
    private val library = File(System.getProperty("reroll.repository"), "testing/importer/library")

    private fun sectionsOf(book: String, anchors: List<String>): List<LibrarySection> =
        library.resolve(book).listFiles().orEmpty().filter { it.extension == "md" }.sortedBy { it.name }
            .mapIndexed { at, file -> LibrarySection(file.readText(), anchors[at]) }

    // Quotes lose their marks; a list, a table under its caption and the first heading's anchor come back.
    @Test
    fun `a page comes back from its library's sections`() {
        // Given
        val sections = sectionsOf("mirefen-hollow", listOf("", "mirefen-hollow", "x", ""))
        val expected = library.resolve("mirefen-hollow.rebuilt.html").readText()

        // When
        val actual = libraryHtml("Mirefen Hollow – A Field Guide", sections)

        // Then
        assertEquals(expected, actual)
    }

    // A heading right above a table is marked as its title, and a section's later headings take no anchor.
    @Test
    fun `a heading above a table is the table's title`() {
        // Given
        val anchors = listOf("", "cinder-hound", "ember-veil", "soot-lantern", "the-grey-matron", "arrival", "sere", "symbols", "appendix")
        val expected = library.resolve("ashfall-bestiary.rebuilt.html").readText()

        // When
        val actual = libraryHtml("The Ashfall Bestiary", sectionsOf("ashfall-bestiary", anchors))

        // Then
        assertEquals(expected, actual)
    }

    // Only a bold line right above a table captions it; one with a paragraph between stays a paragraph alone.
    @Test
    fun `a bold line with a paragraph before the table names no table`() {
        // Given
        val section = LibrarySection(
            "## Kiln Lore\n\n**Ember Notes**\n\nThe kiln hums at dusk.\n\n| Hour | Heat |\n| --- | --- |\n| 1 | Low |",
            "kiln-lore",
        )
        val expected = listOf(
            "<html><head><title>Ember Notes</title></head><body>",
            "<h2 id=\"kiln-lore\">Kiln Lore</h2>",
            "<p><strong>Ember Notes</strong></p>",
            "<p>The kiln hums at dusk.</p>",
            "<table>",
            "<tr><th>Hour</th><th>Heat</th></tr>",
            "<tr><td>1</td><td>Low</td></tr>",
            "</table>",
            "</body></html>",
        ).joinToString("\n")

        // When
        val actual = libraryHtml("Ember Notes", listOf(section))

        // Then
        assertEquals(expected, actual)
    }

    // The star that opens a note is its mark, not the start of the emphasis the note prints further on.
    @Test
    fun `a note under a table keeps its mark beside the emphasis it prints`() {
        // Given
        val section = LibrarySection("## Kiln\n\n| Hour | *Heat* |\n| --- | --- |\n| *Half for a *Hush* lamp. | *b* |", "kiln")
        val expected = listOf(
            "<html><head><title>Ember Notes</title></head><body>",
            "<h2 id=\"kiln\" class=\"Table-Title\">Kiln</h2>",
            "<table>",
            "<tr><th>Hour</th><th><em>Heat</em></th></tr>",
            "<tr><td>*Half for a <em>Hush</em> lamp.</td><td><em>b</em></td></tr>",
            "</table>",
            "</body></html>",
        ).joinToString("\n")

        // When
        val actual = libraryHtml("Ember Notes", listOf(section))

        // Then
        assertEquals(expected, actual)
    }
}
