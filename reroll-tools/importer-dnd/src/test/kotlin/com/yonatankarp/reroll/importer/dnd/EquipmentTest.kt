package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's weapons, armour, tools, gear and treasure read from its saved page.
class EquipmentTest {
    @Test
    fun `a weapon's damage, properties and mastery come from its row and its category from its group, a property's bracket noted`() {
        // Given
        val slugs = listOf(
            "coal-knife",
            "poker",
            "ember-bow",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon row that prints nothing in a column reads that column empty`() {
        // Given
        val slugs = listOf(
            "ash-net",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour reads its base, dexterity cap, strength and stealth from its row and its weight from a column named for it, any other stealth requirement noted`() {
        // Given
        val slugs = listOf(
            "soot-jerkin",
            "slag-plate",
            "kiln-mail",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an armour row that ends before its stealth notes the empty column`() {
        // Given
        val slugs = listOf(
            "ash-cloak",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour naming a bonus, Dexterity or Strength in passing reads none of them, and a stealth of a dash notes nothing`() {
        // Given
        val slugs = listOf(
            "cinder-vest",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty weapon row is read as an empty weapon and ends no group`() {
        // Given
        val slugs = listOf(
            "",
            "poker",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield reads its bonus to armour class`() {
        // Given
        val slugs = listOf(
            "bellows-shield",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool in a chapter of tools reads its price from its heading and its ability and weight from its text`() {
        // Given
        val slugs = listOf(
            "stoker-s-tools",
            "ember-dice",
            "fire-kit",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older book's tools are read one heading under their descriptions, at whatever level those are`() {
        // Given
        val slugs = listOf(
            "glassblower-s-tools",
            "bellows-kit",
        )
        val expected = EquipmentPage.expected("ember-workshop", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-workshop", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adventuring gear reads its price and weight from its row and its description from its heading, a pack its own category`() {
        // Given
        val slugs = listOf(
            "coal-sack",
            "stoker-s-pack",
            "cinder-scroll-faint",
            "cinder-scroll-bright",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear takes its description from a fourth-level heading under the second-level Adventuring Gear chapter alone`() {
        // Given
        val slugs = listOf(
            "coal-sack",
            "bellows",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row linked under a group's heading, in any case, takes the group's name and one that is not keeps its own`() {
        // Given
        val slugs = listOf(
            "saddle-pack",
            "coal-cart",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a focus is slugged without its usage note and keeps it in its name`() {
        // Given
        val slugs = listOf(
            "brass-flame",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `arcane and druidic focuses read their price whether or not a weight is printed`() {
        // Given
        val slugs = listOf(
            "coal-orb",
            "ash-sprig",
        )
        val expected = EquipmentPage.expected("ember-workshop", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-workshop", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gear table's columns other than its name and price are kept as facts in its text`() {
        // Given
        val slugs = listOf(
            "ash-mule",
            "spark-pot",
            "cinder-darts",
            "slag-bar",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `vehicles and packs in a table with no weight column read their price alone, a pack only by its name's end`() {
        // Given
        val slugs = listOf(
            "ember-skiff",
            "ember-pack",
            "kiln-pack-small",
        )
        val expected = EquipmentPage.expected("ember-workshop", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-workshop", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gemstones and art objects are priced by their caption and a gem's bracket describes it`() {
        // Given
        val slugs = listOf(
            "coalstone",
            "",
            "gilded-bellows",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page's magic items are read with its equipment`() {
        // Given
        val slugs = listOf(
            "everburning-coal",
        )
        val expected = EquipmentPage.expected("ember-armoury", "equipment", slugs)

        // When
        val actual = EquipmentPage.actual("ember-armoury", "equipment", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the first weapons and armour tables holding their columns are read, then tools, the gear and treasure tables, and the magic items, in that order`() {
        // Given
        val reads = listOf("ember-armoury" to "equipment", "ember-workshop" to "equipment")
        val expected = reads.map { (page, parser) -> EquipmentPage.expectedSlugs(page, parser) }

        // When
        val actual = reads.map { (page, parser) -> EquipmentPage.slugs(page, parser) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each entry prints into its draft as recorded`() {
        // Given
        val reads = EquipmentPage.READS
        val expected = reads.map { (page, parser) -> EquipmentPage.expectedYaml(page, parser) }

        // When
        val actual = reads.map { (page, parser) -> EquipmentPage.yaml(page, parser) }

        // Then
        assertEquals(expected, actual)
    }
}
