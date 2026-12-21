package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The invented armoury and hoard pages with one thing changed: a shape the pages do not hold whole, read as the port
// chooses where the plan records a difference.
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

    private fun entryOf(html: String, slug: String) = parseEquipmentFromHtml(html, "ember-armoury").single { it.slug == slug }.entry as Value.Mapping

    @Test
    fun `armour printing no number for its armour class is read with no base`() {
        // Given
        val edited = EquipmentPage.html("ember-armoury").replace("<td>Ash Cloak</td><td>10 + Dex modifier</td>", "<td>Ash Cloak</td><td>Special</td>")

        // When
        val actual = entryOf(edited, "ash-cloak")["base"]

        // Then
        assertNull(actual)
    }

    @Test
    fun `a weight with a bracket after it reads the pounds before it`() {
        // Given
        val edited = EquipmentPage.html("ember-armoury").replace("Coal Sack</a></td><td>1 lb.</td>", "Coal Sack</a></td><td>5 lb. (full)</td>")
        val expected = Value.Number(5.0)

        // When
        val actual = entryOf(edited, "coal-sack")["weightLb"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to armour class in a sentence that goes on to a conditional advantage gives no bonus`() {
        // Given
        val item = "<h3 id=\"ash-scales\">Ash Scales</h3>\n<p><em>Armor (Any Medium), Very Rare</em></p>\n" +
            "<p>You have a +1 bonus to Armor Class, and you have Advantage on saving throws against fire.</p>\n"
        val edited = EquipmentPage.html("ember-hoard").replace("<h3 id=\"plain-ash\">", "$item<h3 id=\"plain-ash\">")

        // When
        val actual = (parseMagicItemsFromHtml(edited, "ember-hoard").single { it.slug == "ash-scales" }.entry as Value.Mapping)["bonuses"]

        // Then
        assertNull(actual)
    }
}
