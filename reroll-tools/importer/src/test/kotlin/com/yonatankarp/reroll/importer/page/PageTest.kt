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
        val expected = listOf(Block.Paragraph("Mist.", quote = true, readAloud = true), Block.ListItem("- A jetty", quote = false))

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

    // Which box a quote stands in: a quote box or read-aloud text is read aloud; a sidebar, an aside or a lore box is not.
    @Test
    fun `a read-aloud box is told from a sidebar and each of its paragraphs is marked`() {
        // Given
        val page = """<aside class="text--quote-box"><p>Rain.</p><p>Wind.</p></aside><aside class="text--rules-sidebar"><p>Rule.</p></aside>""" +
            """<aside class="read-aloud-text"><p>Bells.</p></aside><aside class="aside--nine-slice"><p>Lore.</p></aside>"""
        val expected = listOf(
            Block.Paragraph("Rain.", quote = true, readAloud = true),
            Block.Paragraph("Wind.", quote = true, readAloud = true),
            Block.Paragraph("Rule.", quote = true),
            Block.Paragraph("Bells.", quote = true, readAloud = true),
            Block.Paragraph("Lore.", quote = true),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    // Older pages class a sidebar as rules text; a box's word in an id or a link makes no box.
    @Test
    fun `a box is told by its class and never by its id or a link`() {
        // Given
        val page = """<aside class="rules-text" id="FenLaw"><p>Law.</p></aside>""" +
            """<aside class="rules-text" id="readAloud-quote-box"><p>Aloud.</p></aside>""" +
            """<aside id="aside-fen--saying" class="epigraph"><p>Saying.</p></aside>""" +
            """<div data-class="sidebar" id="quote-box"><p>Plain.</p></div><p id="SeasideCave"><a href="#sidebarFen">Linked.</a></p>"""
        val expected = listOf(
            Block.Paragraph("Law.", quote = true),
            Block.Paragraph("Aloud.", quote = true),
            Block.Paragraph("Saying.", quote = false),
            Block.Paragraph("Plain.", quote = false),
            Block.Paragraph("Linked.", quote = false),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    // Only an aside, with no class, whose own id is its heading's and Aside: a sidebar named for itself is none, nor is
    // one named for an earlier heading.
    @Test
    fun `an aside with no class named for the heading before it is a read-aloud box`() {
        // Given
        val page = """<h4 data-chunk-id="x" id="F2FenGate">Fen Gate</h4><aside id="#F2FenGateAside"><p>Reeds part.</p></aside>""" +
            """<aside id="FenTimelineAside"><p>Years.</p></aside><aside class="epigraph" id="F2FenGateAside"><p>Saying.</p></aside>""" +
            """<aside data-chunk-id="F2FenGateAside"><p>Chunk.</p></aside><div id="F2FenGateAside"><p>Division.</p></div>""" +
            """<h4 id="F3Dyke">Dyke</h4><aside id="F2FenGateAside"><p>Late.</p></aside><aside id="F3DykeAside"><p>Water laps.</p></aside>"""
        val expected = listOf(
            Block.Heading(4, "x", "Fen Gate"),
            Block.Paragraph("Reeds part.", quote = true, readAloud = true),
            Block.Paragraph("Years.", quote = false),
            Block.Paragraph("Saying.", quote = false),
            Block.Paragraph("Chunk.", quote = false),
            Block.Paragraph("Division.", quote = false),
            Block.Heading(4, "F3Dyke", "Dyke"),
            Block.Paragraph("Late.", quote = false),
            Block.Paragraph("Water laps.", quote = true, readAloud = true),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the paragraphs and list of a table's cell stay in the cell`() {
        // Given
        val page = """<table><tr><th><p>Bait</p></th><th>Catch</th></tr>""" +
            """<tr><td><p>Worm</p><p>or grub</p></td><td>Fish:<ul><li>eel</li><li>pike</li></ul></td></tr></table><p>After.</p>"""
        val expected = listOf(
            Block.Table("", listOf(listOf("Bait", "Catch"), listOf("Worm or grub", "Fish: eel pike")), quote = false),
            Block.Paragraph("After.", quote = false),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cell the page never closes ends with its table`() {
        // Given
        val page = """<table><tr><td>Fog</td></tr><tr><td></table><p>One.</p><p>Two.</p>"""
        val expected = listOf(
            Block.Table("", listOf(listOf("Fog")), quote = false),
            Block.Paragraph("One.", quote = false),
            Block.Paragraph("Two.", quote = false),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    // The innermost box decides: a sidebar inside a read-aloud box is not read aloud, and the box's own text after it is.
    @Test
    fun `a box inside another box is read aloud as the innermost one says`() {
        // Given
        val page = """<div class="quote-box"><div><p>Near.</p></div><aside class="sidebar"><p>Aside.</p></aside><p>Again.</p></div>""" +
            """<aside class="sidebar"><div class="quote-box"><p>Inner.</p></div></aside>"""
        val expected = listOf(
            Block.Paragraph("Near.", quote = true, readAloud = true),
            Block.Paragraph("Aside.", quote = true),
            Block.Paragraph("Again.", quote = true, readAloud = true),
            Block.Paragraph("Inner.", quote = true, readAloud = true),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    // A box an item of a list holds marks its own paragraph; a heading inside a box stays a heading, never quoted.
    @Test
    fun `a box inside a list item and a heading inside a box`() {
        // Given
        val page = """<ul><li>Path<div class="quote-box"><p>Moss.</p></div></li></ul>""" +
            """<aside class="text--quote-box"><h4>The Gate</h4><p>Iron.</p><table><tr><td>d2</td></tr></table></aside>"""
        val expected = listOf(
            Block.Paragraph("Path", quote = false),
            Block.Paragraph("Moss.", quote = true, readAloud = true),
            Block.Heading(4, "", "The Gate"),
            Block.Paragraph("Iron.", quote = true, readAloud = true),
            Block.Table("", listOf(listOf("d2")), quote = true, readAloud = true),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    // Text standing loose in a box, outside any <p>, is quoted (and marked read aloud) like the box's paragraphs.
    @Test
    fun `loose text in a read-aloud box is quoted and read aloud`() {
        // Given
        val page = """<aside class="text--quote-box">Fog rolls in.</aside><div class="read-aloud-text">A bell <em>tolls</em>.</div>"""
        val expected = listOf(
            Block.Paragraph("Fog rolls in.", quote = true, readAloud = true),
            Block.Paragraph("A bell *tolls*.", quote = true, readAloud = true),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loose text in a sidebar is quoted but not read aloud`() {
        // Given
        val page = """<aside class="aside--note">Keep a torch.</aside><p>After.</p>"""
        val expected = listOf(
            Block.Paragraph("Keep a torch.", quote = true),
            Block.Paragraph("After.", quote = false),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loose text mixed with paragraphs in a box is quoted on both sides`() {
        // Given
        val page = """<aside class="text--quote-box">Before.<p>Middle.</p>After.</aside>Outside."""
        val expected = listOf(
            Block.Paragraph("Before.", quote = true, readAloud = true),
            Block.Paragraph("Middle.", quote = true, readAloud = true),
            Block.Paragraph("After.", quote = true, readAloud = true),
            Block.Paragraph("Outside.", quote = false),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    // The innermost box decides for loose text too, and an unclosed <p> is told by the box it stands in.
    @Test
    fun `loose text in nested boxes is told by the innermost box`() {
        // Given
        val page = """<div class="quote-box">Outer.<aside class="sidebar">Inner.</aside>Back.</div>""" +
            """<aside class="sidebar">Note.<div class="quote-box">Spoken.</div></aside>""" +
            """<div class="quote-box"><p>Open paragraph.</div>"""
        val expected = listOf(
            Block.Paragraph("Outer.", quote = true, readAloud = true),
            Block.Paragraph("Inner.", quote = true),
            Block.Paragraph("Back.", quote = true, readAloud = true),
            Block.Paragraph("Note.", quote = true),
            Block.Paragraph("Spoken.", quote = true, readAloud = true),
            Block.Paragraph("Open paragraph.", quote = true, readAloud = true),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }

    // Closing an element ends every box left open inside it, so a sidebar missing its end tag stops at its container.
    @Test
    fun `an unclosed box ends with the element around it`() {
        // Given
        val page = """<div><aside class="sidebar">Note.</div>Outside."""
        val expected = listOf(
            Block.Paragraph("Note.", quote = true),
            Block.Paragraph("Outside.", quote = false),
        )

        // When
        val actual = blocksOf(page).blocks

        // Then
        assertEquals(expected, actual)
    }
}
