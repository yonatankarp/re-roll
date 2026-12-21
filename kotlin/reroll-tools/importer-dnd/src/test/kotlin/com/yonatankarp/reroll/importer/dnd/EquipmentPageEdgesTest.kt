package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// The invented armoury page with one thing changed: a shape the page does not hold whole.
class EquipmentPageEdgesTest {
    @Test
    fun `a table captioned with a name that is no gear table's reads no gear, even one every script object answers to`() {
        // Given
        val table = "<table><caption>constructor</caption>\n<tr><th>Item</th><th>Cost</th></tr>\n<tr><td>Odd Lump</td><td>1 GP</td></tr>\n</table>\n"
        val edited = EquipmentPage.html("ember-armoury").replace("<h2 id=\"magic-items\">", "$table<h2 id=\"magic-items\">")
        val expected = EquipmentPage.expectedSlugs("ember-armoury", "equipment")

        // When
        val actual = parseEquipmentFromHtml(edited, "ember-armoury").map { it.slug }

        // Then
        assertEquals(expected, actual)
    }
}
