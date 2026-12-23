package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An item's weight, who may attune to it, whether a tool is an artisan's and a tool's ability are kept on the item to be read, as none
// changes anything in play yet.
class ItemKeptReadTest {
    private val file = "equipment/e.yaml"

    private fun anItem(keys: String) = readOf<EquipmentEntry>(file, "a:item/x", "{ id: 'a:item/x', name: X, $keys }")

    private fun aMagicItem(keys: String) = anItem("type: magicItem, category: ring, rarity: rare, text: Shines., $keys")

    private fun aTool(keys: String) = anItem("type: tool, text: Mends., $keys")

    // Where each refusal of the item written as [item] is placed.
    private fun refusedAt(item: String) = toldOf(file, item).map { it.substringBefore(": ") }

    @Test
    fun `a longbow keeps its weight and plays as heavy and tells nothing`() {
        // Given
        val expected = Triple(2.0, true, emptyList<NotPlayedYet>())

        // When
        val read = shipped<EquipmentEntry>("srd52:item/longbow")
        val actual = Triple(read.item.weight, read.gear.wielded()?.properties?.contains(Weapon.Property.Heavy), read.notPlayed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weight of a fraction of a pound is kept as written`() {
        // Given
        val expected = 0.25 to 0.25

        // When
        val read = anItem("type: gear, weightLb: 0.25")
        val actual = read.item.weight to read.weight

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item with no weight written has none`() {
        // Given
        val expected = null

        // When
        val actual = anItem("type: gear").item.weight

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a negative weight is refused at its place`() {
        // Given
        val expected = listOf("0.weightLb")

        // When
        val actual = refusedAt("{ id: 'a:item/x', name: X, type: gear, weightLb: -1 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weight written as words or as endless is refused at its place`() {
        // Given
        val expected = listOf("0.weightLb", "0.weightLb")

        // When
        val actual = listOf("heavy", ".inf").flatMap { refusedAt("{ id: 'a:item/x', name: X, type: gear, weightLb: $it }") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic item keeps who may attune to it and tells nothing of it`() {
        // Given
        val expected = "by a made-up order" to emptyList<NotPlayedYet>()

        // When
        val read = aMagicItem("attunement: true, attunementBy: by a made-up order")
        val actual = read.item.attunementBy to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic item any bearer may attune to names no one`() {
        // Given
        val expected = null

        // When
        val actual = aMagicItem("attunement: true").item.attunementBy

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an artisans tool is kept so and tells nothing of it`() {
        // Given
        val expected = true to emptyList<NotPlayedYet>()

        // When
        val read = shipped<EquipmentEntry>("srd52:item/alchemist-s-supplies")
        val actual = read.item.artisan to read.notPlayed.filter { it.piece == "artisan" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tools ability is kept and tells nothing of it`() {
        // Given
        val expected = Ability.Dexterity to emptyList<NotPlayedYet>()

        // When
        val read = shipped<EquipmentEntry>("srd52:item/thieves-tools")
        val actual = read.item.toolAbility to read.notPlayed.filter { it.piece == "ability" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool with no ability written has none`() {
        // Given
        val expected: Ability? = null

        // When
        val actual = aTool("costCp: 5").item.toolAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool that is not an artisans is kept so`() {
        // Given
        val expected = listOf(false, false)

        // When
        val actual = listOf(aTool("artisan: false"), aTool("costCp: 5")).map { it.item.artisan }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only a tool may be an artisans and only a magic item names who attunes`() {
        // Given
        val expected = listOf("0", "0")

        // When
        val actual = listOf(
            refusedAt("{ id: 'a:item/x', name: X, type: gear, artisan: true }"),
            refusedAt("{ id: 'a:item/x', name: X, type: gear, attunementBy: by anyone }"),
        ).map { it.single() }

        // Then
        assertEquals(expected, actual)
    }
}
