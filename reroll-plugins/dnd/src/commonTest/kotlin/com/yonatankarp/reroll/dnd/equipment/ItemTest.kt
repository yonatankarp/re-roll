package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.treasure.Coins
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ItemTest {
    @Test
    fun `a merchant buys an item back at half its cost, rounded down to the copper`() {
        // Given: each cost in copper, and what a merchant pays for it
        val table = listOf(7500 to 3750, 1500 to 750, 2500 to 1250, 200 to 100, 3 to 1, 2 to 1)
        val expected = table.map { (_, paid) -> Coins.of(paid) }

        // When
        val actual = table.map { (cost, _) -> Item("Chain Mail", Coins.of(cost), null).resale }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item worth a single copper fetches nothing`() {
        // Given
        val item = Item("Chalk", Coins.of(1), null)
        val expected = null

        // When
        val actual = item.resale

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item with no price fetches nothing`() {
        // Given
        val ring = Item("Ring of Protection", null, null)
        val expected = null

        // When
        val actual = ring.resale

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item has a name`() {
        // Given
        val expected = "An item has a name"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Item(" ", Coins.of(100), null) }.message

        // Then
        assertEquals(expected, actual)
    }
}
