package com.yonatankarp.reroll.importer.library

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

// A made-up page cut into its library, what each section keeps, and the page made again from the library.
class LibraryRoundTripTest {
    private val tome = buildLibrary(
        """<html><head><title>Test Tome</title></head><body>
<h1 id="Ch1">Chapter One: Lands</h1><p>Intro words here.</p>
<h2 id="Moss">Mossy Keep</h2>
<p>A <strong>damp</strong> keep &amp; its cellar.</p>
<aside class="text--quote-box"><p>Read this aloud.</p></aside>
<table><caption><h4 id="c">Smells</h4></caption><thead><tr><th>Roll</th><th>Smell</th></tr></thead><tbody><tr><td>1</td><td>Rot</td></tr><tr><td>2</td><td>a|b</td></tr></tbody></table>
<h4 id="Deep">Deep Cellar</h4><ul><li>one</li><li>two</li></ul>
<h2 id="Empty">Nothing Here</h2>
<h2 id="Gob">Goblin NPCs</h2><p>Grizzle is sly.</p>
<figure><p>art credit</p></figure>
</body></html>""",
    )

    @Test
    fun `a section keeps its emphasis quotes tables and deeper headings`() {
        // Given
        val expected = listOf(
            "A **damp** keep & its cellar.", "> Read this aloud.", "**Smells**",
            "| Roll | Smell |\n| --- | --- |\n| 1 | Rot |\n| 2 | a\\|b |", "#### Deep Cellar\n\n- one\n\n- two",
        )

        // When
        val keep = tome.files[tome.entries[1].file].orEmpty()
        val actual = expected.filter { it in keep }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page's art is in none of its sections`() {
        // When
        val actual = tome.files.values.any { "art credit" in it }

        // Then
        assertFalse(actual)
    }

    // Only the headings are held: a bold line above a table comes back as its paragraph as well as the table's caption.
    @Test
    fun `the page made again from a library has the same title and sections`() {
        // Given
        val expected = tome.title to tome.entries.map { Triple(it.path, it.anchor, it.file) }

        // When
        val page = libraryHtml(tome.title, tome.entries.map { LibrarySection(tome.files[it.file].orEmpty(), it.anchor) })
        val again = buildLibrary(page)
        val actual = again.title to again.entries.map { Triple(it.path, it.anchor, it.file) }

        // Then
        assertEquals(expected, actual)
    }
}
