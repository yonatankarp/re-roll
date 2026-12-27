package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.treasure.Coins
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class InventoryTest {
    @Test
    fun `found items join what is carried, the stowed ones in the pack`() {
        // Given
        val creature = hero(inventory = carrying(listOf(LONGSWORD)))
        val expected = carrying(listOf(LONGSWORD, HEALING_POTION, DAGGER), stowed = listOf(HEALING_POTION))

        // When
        val actual = creature.after(
            DndEvent.TreasureFound(HERO, gold(10), listOf(HEALING_POTION, DAGGER), listOf(HEALING_POTION)),
        ).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `finding an item already carried carries it twice`() {
        // Given
        val creature = hero(inventory = carrying(listOf(DAGGER), stowed = listOf(HEALING_POTION)))
        val expected = carrying(listOf(DAGGER, DAGGER), stowed = listOf(HEALING_POTION, DAGGER))

        // When
        val actual = creature.after(DndEvent.TreasureFound(HERO, gold(3), listOf(DAGGER), listOf(DAGGER))).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `finding nothing changes nothing carried`() {
        // Given
        val creature = hero(inventory = carrying(listOf(LONGSWORD), stowed = listOf(LONGSWORD)))
        val expected = carrying(listOf(LONGSWORD), stowed = listOf(LONGSWORD))

        // When
        val actual = creature.after(DndEvent.TreasureFound(HERO, Coins.None, emptyList(), emptyList())).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changing gear stows what it names and keeps everything carried`() {
        // Given
        val creature = hero(
            inventory = carrying(listOf(LONGSWORD, SHIELD, HEALING_POTION), stowed = listOf(HEALING_POTION)),
        )
        val expected = carrying(listOf(LONGSWORD, SHIELD, HEALING_POTION), stowed = listOf(HEALING_POTION, SHIELD))

        // When
        val actual = creature.after(DndEvent.GearChanged(HERO, listOf(HEALING_POTION, SHIELD))).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changing gear to stow nothing takes everything out of the pack`() {
        // Given
        val creature = hero(inventory = carrying(listOf(LONGSWORD, HEALING_POTION), stowed = listOf(HEALING_POTION)))
        val expected = carrying(listOf(LONGSWORD, HEALING_POTION))

        // When
        val actual = creature.after(DndEvent.GearChanged(HERO, emptyList())).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `treasure one creature takes leaves the gear of another as it was`() {
        // Given
        val state = DndState(listOf(hero(), foe(inventory = carrying(listOf(item("scimitar"))))))
        val expected = carrying(listOf(item("scimitar")))

        // When
        val actual = state.after(
            DndEvent.TreasureFound(HERO, gold(5), listOf(SHIELD), emptyList()),
        ).actors.getValue(FOE).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an inventory keeps its items as they were given`() {
        // Given
        val items = mutableListOf(LONGSWORD)
        val stowed = mutableListOf(HEALING_POTION)
        val inventory = carrying(items, stowed)
        val expected = carrying(listOf(LONGSWORD), stowed = listOf(HEALING_POTION))

        // When
        val actual = inventory.also {
            items += SHIELD
            stowed += SHIELD
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `found treasure keeps its items as they were given`() {
        // Given
        val items = mutableListOf(DAGGER)
        val found = DndEvent.TreasureFound(HERO, gold(1), items, emptyList())
        val expected = listOf(DAGGER)

        // When
        val actual = found.also { items += SHIELD }.items

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changed gear keeps its stowed items as they were given`() {
        // Given
        val stowed = mutableListOf(SHIELD)
        val changed = DndEvent.GearChanged(HERO, stowed)
        val expected = listOf(SHIELD)

        // When
        val actual = changed.also { stowed += DAGGER }.stowed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stowing an item not carried stows it all the same`() {
        // Given
        val creature = hero(inventory = carrying(listOf(LONGSWORD)))
        val expected = carrying(listOf(LONGSWORD), stowed = listOf(item("rope")))

        // When
        val actual = creature.after(DndEvent.GearChanged(HERO, listOf(item("rope")))).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `found treasure keeps its stowed items as they were given`() {
        // Given
        val stowed = mutableListOf(HEALING_POTION)
        val found = DndEvent.TreasureFound(HERO, gold(1), listOf(HEALING_POTION), stowed)
        val expected = listOf(HEALING_POTION)

        // When
        val actual = found.also { stowed += SHIELD }.stowed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two finds that stow different items are not the same`() {
        // Given
        val stowingTheShield = DndEvent.TreasureFound(HERO, gold(1), listOf(SHIELD), listOf(SHIELD))
        val expected = stowingTheShield

        // When
        val actual = DndEvent.TreasureFound(HERO, gold(1), listOf(SHIELD), emptyList())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two gear changes that stow different items are not the same`() {
        // Given
        val stowingTheShield = DndEvent.GearChanged(HERO, listOf(SHIELD))
        val expected = stowingTheShield

        // When
        val actual = DndEvent.GearChanged(HERO, emptyList())

        // Then
        assertNotEquals(expected, actual)
    }
}
