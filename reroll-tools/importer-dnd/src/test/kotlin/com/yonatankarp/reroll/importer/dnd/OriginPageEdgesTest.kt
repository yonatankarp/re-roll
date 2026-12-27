package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The invented origins page with one thing changed: a shape the page does not hold whole, read as recorded over the
// same edited page.
class OriginPageEdgesTest {
    private val page = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/pages/ember-origins.html").readText()

    private fun species(html: String, slug: String) = parseSpeciesFromHtml(html, "ember-origins").first { it.slug == slug }

    @Test
    fun `a size line naming one size twice is no choice of size`() {
        // Given
        val edited = page.replace("<strong>Size:</strong> Medium</p>\n<p><strong>Speed:</strong> fast", "<strong>Size:</strong> Medium (a Medium build)</p>\n<p><strong>Speed:</strong> fast")
        val expected = emptyList<String>()

        // When
        val actual = species(edited, "plain-kin").notes

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species under its own heading keeps in its text what follows its traits, another heading of traits too`() {
        // Given
        val table = "<table><tr><th>d4</th><th>Hearth</th></tr><tr><td>1</td><td>A forge</td></tr></table>\n"
        val edited = page.replace(table, "$table<h4 id=\"hearth-traits\">Hearth Traits</h4>\n<p>Hearths differ from home to home.</p>\n")
        val expected = "Cinderfolk are born of the hearth.\nSize: Medium (about 5 feet tall) or Small (about 3 feet tall), chosen when you select " +
            "this species\nHearth Traits\nHearths differ from home to home."

        // When
        val actual = (species(edited, "cinderfolk").entry as Value.Mapping)["text"].let { (it as Value.Text).text }

        // Then
        assertEquals(expected, actual)
    }
}
