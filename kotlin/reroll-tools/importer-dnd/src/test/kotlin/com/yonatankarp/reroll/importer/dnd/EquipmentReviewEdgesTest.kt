package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import kotlin.test.Test
import kotlin.test.assertEquals

// The invented armoury and hoard pages with one thing changed: shapes found in review that the pages do not hold.
class EquipmentReviewEdgesTest {
    @Test
    fun `an item with two thousand pictures between its name and its line is still read`() {
        // Given
        val pictures = "<figure><img src=\"crown-2.png\"></figure>\n".repeat(2000)
        val edited = EquipmentPage.html("ember-hoard").replace("<figure><img src=\"crown-2.png\"></figure>\n", pictures)
        val expected = EquipmentPage.expectedSlugs("ember-hoard", "magic-items")

        // When
        val actual = parseMagicItemsFromHtml(edited, "ember-hoard").map { it.slug }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weight printed with a half reads the half`() {
        // Given
        val edited = EquipmentPage.html("ember-armoury").replace("Coal Sack</a></td><td>1 lb.</td>", "Coal Sack</a></td><td>1½ lb.</td>")
        val expected = Value.Number(1.5)

        // When
        val actual = (parseEquipmentFromHtml(edited, "ember-armoury").single { it.slug == "coal-sack" }.entry as? Value.Mapping)?.get("weightLb")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconditional bonus to armour class, saving throws and spell attacks listed together gives all three`() {
        // Given
        val item = "<h3 id=\"ash-rod\">Ash Rod</h3>\n<p><em>Staff, Very Rare</em></p>\n" +
            "<p>Held, it grants a +2 bonus to Armor Class, saving throws, and spell attack rolls.</p>\n"
        val edited = EquipmentPage.html("ember-hoard").replace("<h3 id=\"plain-ash\">", "$item<h3 id=\"plain-ash\">")
        val expected = listOf("ac", "savingThrows", "spellAttack")

        // When
        val bonuses = (parseMagicItemsFromHtml(edited, "ember-hoard").single { it.slug == "ash-rod" }.entry as? Value.Mapping)?.get("bonuses")
        val actual = (bonuses as? Value.Sequence)?.items.orEmpty().map { ((it as? Value.Mapping)?.get("to") as? Value.Text)?.text }

        // Then
        assertEquals(expected, actual)
    }
}
