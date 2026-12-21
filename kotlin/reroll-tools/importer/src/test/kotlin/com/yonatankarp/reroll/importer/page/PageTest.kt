package com.yonatankarp.reroll.importer.page

import kotlin.test.Test
import kotlin.test.assertEquals

// A saved page read into its title and blocks.
class PageTest {
    // The page holds a book's markup shapes: entities, a read-aloud box and a sidebar, lists of both kinds, a table
    // with a heading in its caption, a spanning cell, a pipe and a short row, and the parts that are not text.
    @Test
    fun `a saved page reads into its title and its blocks in order`() {
        // Given
        val page = testPage("mirefen-hollow.html")
        val expected = testPage("mirefen-hollow.blocks.md")

        // When
        val read = blocksOf(page)
        val actual = (listOf("title: ${read.title}") + read.blocks.map(::render)).joinToString("\n\n") + "\n"

        // Then
        assertEquals(expected, actual)
    }

    // An id is taken from any attribute ending in id; a heading in a table's caption is no heading.
    @Test
    fun `a heading keeps its level and id and loses its emphasis`() {
        // Given
        val page = testPage("mirefen-hollow.html")
        val expected = listOf(
            Block.Heading(1, "mirefen-hollow", "Mirefen Hollow"),
            Block.Heading(2, "x", "The Fen Witch"),
            Block.Heading(4, "", "Bargaining"),
            Block.Heading(3, "", "Things Found 5 6 in the Mud"),
        )

        // When
        val actual = blocksOf(page).blocks.filterIsInstance<Block.Heading>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item of a list in a read-aloud box is not itself quoted`() {
        // Given
        val page = """<div class="quote-box"><p>Mist.</p><ul><li>A jetty</li></ul></div>"""
        val expected = listOf(Block.Paragraph("Mist.", quote = true), Block.ListItem("- A jetty", quote = false))

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading in a table's caption breaks none of the caption's text`() {
        // Given
        val page = """<table><caption>Table 2: <h3>Fen Weather</h3> by season</caption><tr><td>Fog</td></tr></table>"""
        val expected = listOf(Block.Table("Table 2: Fen Weather by season", listOf(listOf("Fog")), quote = false))

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }
}
