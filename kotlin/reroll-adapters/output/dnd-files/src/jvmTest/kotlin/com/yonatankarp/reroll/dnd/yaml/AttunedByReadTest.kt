package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

private const val STAFF = "{ id: 'a:item/x', name: X, type: magicItem, category: staff, rarity: rare, text: Hums., attunement: true"

/** The staff read with [more] keys written after its own. */
private fun staff(more: String): EquipmentEntry = readOf("equipment/e.yaml", "a:item/x", "$STAFF$more }")

// Who may attune to a magic item: its `attuneBy` classes, species and the items one must be attuned to are read; its
// creature types are told as not played; and an item whose `attunementBy` words have no `attuneBy` beside them asks
// what the rules can't check, so no one may.
class AttunedByReadTest {
    @Test
    fun `a magic item's classes, species and the items attuned to that let one attune are read`() {
        // Given
        val belt = requireNotNull(ContentId.parse("a:item/belt"))
        val expected = Item.AttunedBy(setOf("sorcerer", "wizard"), setOf("dwarf"), setOf(belt))

        // When
        val actual = staff(", attuneBy: { classes: [sorcerer, wizard], species: [dwarf], attunedTo: ['a:item/belt'] }").item.attunedBy

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic item that names no one who may attune lets anyone`() {
        // Given
        val expected: Item.AttunedBy? = null

        // When
        val actual = staff("").item.attunedBy

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic item whose words name who may attune with no attuneBy beside them lets no one`() {
        // Given
        val expected = Item.AttunedBy.NoOne

        // When
        val actual = staff(", attunementBy: a creature of some sort").item.attunedBy

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature type that may attune is told as not played, and lets no one`() {
        // Given
        val expected = listOf(NotPlayedYet("attuneBy.creatureTypes", "creatureTypes")) to Item.AttunedBy.NoOne

        // When
        val actual = staff(", attuneBy: { creatureTypes: [humanoid] }").let { it.notPlayed to it.item.attunedBy }

        // Then
        assertEquals(expected, actual)
    }
}
