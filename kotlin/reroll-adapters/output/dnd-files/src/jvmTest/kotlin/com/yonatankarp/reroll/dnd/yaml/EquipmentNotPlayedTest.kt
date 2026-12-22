package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What the rules do not play of an item is told at its place, in the order read, and the rest of the item still plays.
class EquipmentNotPlayedTest {
    private val file = "equipment/e.yaml"

    @Test
    fun `a weapons loading property and its weight are not played yet`() {
        // Given
        val expected = listOf(NotPlayedYet("weightLb", "weightLb"), NotPlayedYet("properties.2", "loading"))

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/heavy-crossbow").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon with a property not played yet keeps the properties it plays, heavy among them`() {
        // Given
        val expected = setOf(
            com.yonatankarp.reroll.dnd.equipment.Weapon.Property.Ammunition,
            com.yonatankarp.reroll.dnd.equipment.Weapon.Property.Heavy,
            com.yonatankarp.reroll.dnd.equipment.Weapon.Property.TwoHanded,
        )

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/heavy-crossbow").gear.wielded()?.properties

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic ring tells nothing, its sort and rarity kept to be read`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/ring-of-protection").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic items bonus to anything but armor class and saves is told at its place and left out`() {
        // Given
        val expected = Pair(listOf(NotPlayedYet("bonuses.0.to", "attack")), listOf(Item.Bonus(Item.Bonus.To.SavingThrows, 2)))

        // When
        val actual = readOf<EquipmentEntry>(
            file, "a:item/x",
            "{ id: 'a:item/x', name: X, type: magicItem, category: ring, rarity: rare, text: Shines., bonuses: [{ to: attack, amount: 1 }, { to: savingThrows, amount: 2 }] }",
        ).let { it.notPlayed to it.item.bonuses }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic items bonus only with some weapons is told and left out`() {
        // Given
        val expected = Pair(listOf(NotPlayedYet("bonuses.0.weapons", "weapons")), emptyList<Item.Bonus>())

        // When
        val actual = readOf<EquipmentEntry>(
            file, "a:item/x",
            "{ id: 'a:item/x', name: X, type: magicItem, category: ring, rarity: rare, text: Shines., bonuses: [{ to: ac, amount: 1, weapons: [longbow] }] }",
        ).let { it.notPlayed to it.item.bonuses }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item with nothing the rules do not play tells nothing`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = readOf<EquipmentEntry>(
            file, "a:item/x",
            "{ id: 'a:item/x', name: X, costCp: 5, type: shield, bonus: 2 }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pieces a gear item does not play are told in the order read whatever order they are written in`() {
        // Given
        val expected = listOf("weightLb", "activation", "uses").map { NotPlayedYet(it, it) }

        // When
        val actual = readOf<EquipmentEntry>(
            file, "a:item/x",
            "{ uses: 2, activation: { cost: [action] }, category: adventuring, id: 'a:item/x', name: X, weightLb: 1, type: gear }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty activation does nothing and is not told`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = readOf<EquipmentEntry>(file, "a:item/x", "{ id: 'a:item/x', name: X, type: gear, activation: {} }").notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
