package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's magic items read from its saved page, each found by the line under its name.
class MagicItemsTest {
    @Test
    fun `a weapon in several rarities gives each its bonus to attack and damage rolls`() {
        // Given
        val slugs = listOf(
            "ember-blade-1-2-or-3",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour and a wand in several rarities give each its bonus to armour class or to spell attacks, with or without a space before it, and attunement is read`() {
        // Given
        val slugs = listOf(
            "soot-mail-1-2-or-3",
            "kindling-wand",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rarities whose text names nothing a bonus applies to are versions with no bonus`() {
        // Given
        val slugs = listOf(
            "hearth-ring",
            "ember-staff",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item of one rarity reads its category and rarity in any case`() {
        // Given
        val slugs = listOf(
            "spark-charm",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconditional bonus printed once is read for each thing it applies to, a sentence ending at any stop`() {
        // Given
        val slugs = listOf(
            "ward-of-cinders",
            "cinder-buckle",
            "ember-maul",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a worked example of moving a bonus gives no bonus of its own, and attunement by no one names no one`() {
        // Given
        val slugs = listOf(
            "tongs-of-guarding",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus under a condition in any case, printed twice, or given with allies after an action is not read`() {
        // Given
        val slugs = listOf(
            "sooty-cap",
            "poker-of-might",
            "stoking-rod",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one rarity with its bonus in brackets plays in part with no bonus read`() {
        // Given
        val slugs = listOf(
            "spark-gloves",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion's healing comes from its table headed HP Regained, a row with no dice or no rarity left out`() {
        // Given
        val slugs = listOf(
            "tonics-of-warmth",
            "tonic-of-embers",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rarity that varies or goes by figurine gives no versions`() {
        // Given
        val slugs = listOf(
            "figurines-of-ash",
            "coal-stones",
            "mystery-scroll",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pictures between an item's name and its line are passed over`() {
        // Given
        val slugs = listOf(
            "ash-crown",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a nested item is its own entry and not part of its parent's text, while a heading that is no item is`() {
        // Given
        val slugs = listOf(
            "smoke-orb",
            "smoke-orb-of-sight",
        )
        val expected = EquipmentPage.expected("ember-hoard", "magic-items", slugs)

        // When
        val actual = EquipmentPage.actual("ember-hoard", "magic-items", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading with no item line under it, or one in a table's caption, is no item`() {
        // Given
        val reads = listOf("ember-hoard" to "magic-items")
        val expected = reads.map { (page, parser) -> EquipmentPage.expectedSlugs(page, parser) }

        // When
        val actual = reads.map { (page, parser) -> EquipmentPage.slugs(page, parser) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading whose next block is no paragraph or picture is no item, even with an item line after that block`() {
        // Given
        val item = "<h3 id=\"ash-box\">Ash Box</h3>\n<pre>Boxed</pre>\n<p>Wondrous Item, Rare</p>\n"
        val edited = EquipmentPage.html("ember-hoard").replace("<h3 id=\"plain-ash\">", "$item<h3 id=\"plain-ash\">")
        val expected = EquipmentPage.expectedSlugs("ember-hoard", "magic-items")

        // When
        val actual = parseMagicItemsFromHtml(edited, "ember-hoard").map { it.slug }

        // Then
        assertEquals(expected, actual)
    }
}
