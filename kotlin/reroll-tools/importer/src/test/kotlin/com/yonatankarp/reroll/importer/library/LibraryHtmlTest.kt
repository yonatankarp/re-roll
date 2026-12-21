package com.yonatankarp.reroll.importer.library

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's page made again from its library, for a book whose saved page is gone.
class LibraryHtmlTest {
    private val library = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/library")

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
}
