package com.yonatankarp.reroll.fidelity.readaloud

import kotlin.test.Test
import kotlin.test.assertEquals

// A scene's read-aloud text found on the book's saved page.
class ReadAloudTextTest {
    @Test
    fun `the boxes named under the heading are read as plain text up to the next heading`() {
        // Given
        val sources = listOf(
            ReadAloudSource("First", listOf(1), null),
            ReadAloudSource("First", listOf(1, 0), listOf(2, 0)),
            ReadAloudSource("Next", listOf(0), null),
        )
        val expected = listOf("One & done—truly.\n\nTwo's here, \"now\".", "Skip me.\n\nOne & done—truly.", "Under next.")

        // When
        val actual = sources.map { readAloudText(SAVED_PAGE, it) }

        // Then
        assertEquals(expected, actual)
    }

    // The boxes the importer marks in the library, whatever their class or element, and none it takes for a sidebar.
    @Test
    fun `every box the library marks as read aloud is counted and a sidebar is not`() {
        // Given
        val page = """<h4 id="Gate">Gate</h4><aside class="text--rules-sidebar"><p>Rule.</p></aside>""" +
            """<aside id="FenTimelineAside"><p>Years.</p></aside><aside id="GateAside"><p>Reeds part.</p></aside><div class="read-aloud-text"><p>Bells.</p></div><p>More.</p>"""
        val expected = listOf("Reeds part.", "Bells.")

        // When
        val actual = listOf(0, 1).map { readAloudText(page, ReadAloudSource("Gate", listOf(it), null)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paragraph is trimmed of a byte order mark and keeps a file separator, which is not whitespace to it`() {
        // Given
        val page = """<h2 id="A">A</h2><aside class="text--quote-box"><p>&#xFEFF;Trailing &#28;</p></aside>"""
        val expected = "Trailing \u001C"

        // When
        val actual = readAloudText(page, ReadAloudSource("A", listOf(0), null))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a box a paragraph or a heading that is not there and an unknown entity are refused`() {
        // Given
        val cases = listOf(
            SAVED_PAGE to ReadAloudSource("First", listOf(2), null),
            SAVED_PAGE to ReadAloudSource("First", listOf(1), listOf(5)),
            SAVED_PAGE to ReadAloudSource("not-this", listOf(0), null),
            """<h2 id="A">A</h2><aside class="text--quote-box"><p>x &bogus; y</p></aside>""" to ReadAloudSource("A", listOf(0), null),
        )
        val expected = listOf(
            "\"First\" has no read-aloud box 2",
            "\"First\" has no paragraph 5",
            "No heading with id \"not-this\"",
            "Unknown entity &bogus;",
        )

        // When
        val actual = cases.map { (page, source) -> runCatching { readAloudText(page, source) }.exceptionOrNull()?.message }

        // Then
        assertEquals(expected, actual)
    }
}
