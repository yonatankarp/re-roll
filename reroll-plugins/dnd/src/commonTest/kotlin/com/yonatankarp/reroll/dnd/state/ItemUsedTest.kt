package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class ItemUsedTest {
    @Test
    fun `an item used up takes one copy of it from what is carried`() {
        // Given
        val creature = hero(inventory = carrying(listOf(HEALING_POTION, LONGSWORD, HEALING_POTION)))
        val expected = carrying(listOf(LONGSWORD, HEALING_POTION))

        // When
        val actual = creature.after(DndEvent.ItemUsed(HERO, HEALING_POTION)).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item used up leaves the pack as it was`() {
        // Given
        val creature = hero(inventory = carrying(listOf(HEALING_POTION, HEALING_POTION), stowed = listOf(HEALING_POTION)))
        val expected = carrying(listOf(HEALING_POTION), stowed = listOf(HEALING_POTION))

        // When
        val actual = creature.after(DndEvent.ItemUsed(HERO, HEALING_POTION)).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `using up an item not carried changes nothing carried`() {
        // Given
        val creature = hero(inventory = carrying(listOf(LONGSWORD), stowed = listOf(DAGGER)))
        val expected = carrying(listOf(LONGSWORD), stowed = listOf(DAGGER))

        // When
        val actual = creature.after(DndEvent.ItemUsed(HERO, HEALING_POTION)).inventory

        // Then
        assertEquals(expected, actual)
    }
}
