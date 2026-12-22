package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Each thing wrong with an item is told at its place in its file, every one of them, in the order read. A weapon that
// fires ammunition may print no range; one thrown may not.
class EquipmentFlawsTest {
    private val file = "equipment/e.yaml"

    private fun weapon(rest: String) = "{ id: 'a:item/x', name: X, type: weapon, category: simple, mastery: vex, $rest }"

    @Test
    fun `a weapons damage of both dice and a flat number is refused`() {
        // Given
        val expected = listOf("0.damage: not written in any way allowed here")

        // When
        val actual = toldOf(file, weapon("damage: { dice: 1d6, flat: 1, type: piercing }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapons damage of neither dice nor a flat number is refused`() {
        // Given
        val expected = listOf("0.damage: not written in any way allowed here")

        // When
        val actual = toldOf(file, weapon("damage: { type: piercing }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon that fires ammunition and prints no range is read`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOf(file, weapon("damage: { dice: 1d6, type: piercing }, properties: [ammunition]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown weapon needs a range`() {
        // Given
        val expected = listOf("0.range: not written in any way allowed here")

        // When
        val actual = toldOf(file, weapon("damage: { dice: 1d6, type: piercing }, properties: [thrown]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown weapon that fires ammunition too needs a range`() {
        // Given
        val expected = listOf("0.range: not written in any way allowed here")

        // When
        val actual = toldOf(file, weapon("damage: { dice: 1d6, type: piercing }, properties: [ammunition, thrown]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon that is neither thrown nor fires ammunition has no range`() {
        // Given
        val expected = listOf("0.range: not written in any way allowed here")

        // When
        val actual = toldOf(file, weapon("damage: { dice: 1d6, type: piercing }, range: { normal: 20, long: 60 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long range shorter than the normal one is refused`() {
        // Given
        val expected = listOf("0.range.long: must be at least 80")

        // When
        val actual = toldOf(file, weapon("damage: { dice: 1d6, type: piercing }, properties: [thrown], range: { normal: 80, long: 60 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a property nobody knows is told wherever it is in the list`() {
        // Given
        val told = "must be one of \"ammunition\", \"finesse\", \"heavy\", \"light\", \"reach\", \"thrown\", " +
            "\"twoHanded\", \"versatile\", \"loading\", \"range\""
        val expected = listOf("0.properties.0: $told", "1.properties.1: $told", "2.properties.2: $told")

        // When
        val actual = toldOf(
            file,
            weapon("damage: { dice: 1d6, type: piercing }, properties: [spiky, finesse, light]").replace("item/x", "item/x0"),
            weapon("damage: { dice: 1d6, type: piercing }, properties: [finesse, spiky, light]").replace("item/x", "item/x1"),
            weapon("damage: { dice: 1d6, type: piercing }, properties: [finesse, light, spiky]").replace("item/x", "item/x2"),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key no item has is told after the keys read`() {
        // Given
        val expected = listOf("0.mastery: must be one of \"cleave\", \"graze\", \"nick\", \"push\", \"sap\", \"slow\", \"topple\", \"vex\"", "0: unknown key \"spikes\"")

        // When
        val actual = toldOf(file, "{ spikes: 3, id: 'a:item/x', name: X, type: weapon, category: simple, mastery: sharp, damage: { dice: 1d6, type: piercing } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item of no type the content knows is refused`() {
        // Given
        val expected = listOf("0.type: must be one of \"weapon\", \"armor\", \"shield\", \"gear\", \"tool\", \"magicItem\"")

        // When
        val actual = toldOf(file, "{ id: 'a:item/x', name: X, type: trinket }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item named with spaces only is refused`() {
        // Given
        val expected = listOf("0.name: must not be blank")

        // When
        val actual = toldOf(file, "{ id: 'a:item/x', name: '  ', type: shield, bonus: 2 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour that lets in less than no dexterity or needs more strength than a score can be is refused`() {
        // Given
        val expected = listOf("0.maxDex: must be at least 0", "0.strength: must be at most 30")

        // When
        val actual = toldOf(file, "{ id: 'a:item/x', name: X, type: armor, armorType: medium, base: 14, addDex: true, maxDex: -1, strength: 31 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing of neither dice nor a bonus is refused`() {
        // Given
        val expected = listOf("0.healing: not written in any way allowed here")

        // When
        val actual = toldOf(file, "{ id: 'a:item/x', name: X, type: gear, healing: {} }")

        // Then
        assertEquals(expected, actual)
    }
}
