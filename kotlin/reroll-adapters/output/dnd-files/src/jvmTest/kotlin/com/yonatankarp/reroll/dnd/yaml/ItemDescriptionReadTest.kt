package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.equipment.Item
import kotlin.test.Test
import kotlin.test.assertEquals

// What sort of thing an item is and how rare, as its file says, kept on the item to be read and changing nothing in play.
class ItemDescriptionReadTest {
    private val file = "equipment/e.yaml"

    private fun aMagicItem(keys: String) = "{ id: 'a:item/x', name: X, type: magicItem, text: Shines., $keys }"

    @Test
    fun `a magic ring keeps its sort and rarity`() {
        // Given
        val expected = Item.Category.Ring to Item.Rarity.Rare

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/ring-of-protection").item.let { it.category to it.rarity }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a very rare scroll keeps its rarity`() {
        // Given
        val expected = Item.Category.Scroll to Item.Rarity.VeryRare

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/spell-scroll-teleport").item.let { it.category to it.rarity }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wondrous item whose rarity varies keeps both`() {
        // Given
        val expected = Item.Category.WondrousItem to Item.Rarity.Varies

        // When
        val actual = readOf<EquipmentEntry>(file, "a:item/x", aMagicItem("category: wondrousItem, rarity: varies"))
            .item.let { it.category to it.rarity }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear keeps its sort and has no rarity`() {
        // Given
        val expected = Item.Category.Vehicle to null

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/rowboat").item.let { it.category to it.rarity }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear with no sort written has none`() {
        // Given
        val expected = null

        // When
        val actual = readOf<EquipmentEntry>(file, "a:item/x", "{ id: 'a:item/x', name: X, type: gear }").item.category

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon has no sort of its own beside its weapon category`() {
        // Given
        val expected = null

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/trident").item.category

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool has neither sort nor rarity`() {
        // Given
        val expected = null to null

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/thieves-tools").item.let { it.category to it.rarity }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour has neither sort nor rarity`() {
        // Given
        val expected = null to null

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/chain-mail").item.let { it.category to it.rarity }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear may not be of a magic items sort`() {
        // Given
        val expected = listOf(
            "0.category: must be one of \"adventuring\", \"ammunition\", \"explosive\", \"focus\", \"mount\", \"pack\", " +
                "\"tack\", \"treasure\", \"vehicle\"",
        )

        // When
        val actual = toldOf(file, "{ id: 'a:item/x', name: X, type: gear, category: ring }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic item may not be of gears sort`() {
        // Given
        val expected = listOf(
            "0.category: must be one of \"armor\", \"potion\", \"ring\", \"rod\", \"scroll\", \"staff\", \"wand\", " +
                "\"weapon\", \"wondrousItem\"",
        )

        // When
        val actual = toldOf(file, aMagicItem("category: adventuring, rarity: rare"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic item needs its sort`() {
        // Given
        val expected = listOf(
            "0.category: must be one of \"armor\", \"potion\", \"ring\", \"rod\", \"scroll\", \"staff\", \"wand\", " +
                "\"weapon\", \"wondrousItem\"",
        )

        // When
        val actual = toldOf(file, aMagicItem("rarity: rare"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic item needs its rarity`() {
        // Given
        val expected = listOf(
            "0.rarity: must be one of \"common\", \"uncommon\", \"rare\", \"veryRare\", \"legendary\", \"artifact\", \"varies\"",
        )

        // When
        val actual = toldOf(file, aMagicItem("category: ring"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rarity the content does not know is refused`() {
        // Given
        val expected = listOf(
            "0.rarity: must be one of \"common\", \"uncommon\", \"rare\", \"veryRare\", \"legendary\", \"artifact\", \"varies\"",
        )

        // When
        val actual = toldOf(file, aMagicItem("category: ring, rarity: mythic"))

        // Then
        assertEquals(expected, actual)
    }
}
