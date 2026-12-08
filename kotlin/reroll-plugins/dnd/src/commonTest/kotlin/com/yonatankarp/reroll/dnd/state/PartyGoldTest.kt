package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.treasure.Coins
import kotlin.test.Test
import kotlin.test.assertEquals

class PartyGoldTest {
    @Test
    fun `found gold joins the purse`() {
        // Given
        val state = DndState(listOf(hero()), Coins.of(1250))
        val expected = Coins.of(2250)

        // When
        val actual = state.after(DndEvent.TreasureFound(HERO, gold(10), emptyList(), emptyList())).gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party with no gold yet keeps what it finds`() {
        // Given
        val state = DndState(listOf(hero()))
        val expected = gold(25)

        // When
        val actual = state.after(DndEvent.TreasureFound(HERO, gold(25), listOf(SHIELD), emptyList())).gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold spent comes out of the purse`() {
        // Given
        val state = DndState(listOf(hero()), gold(30))
        val expected = Coins.of(2750)

        // When
        val actual = state.after(DndEvent.GoldSpent(Coins.of(250))).gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a single copper piece spent comes out of the purse`() {
        // Given
        val state = DndState(listOf(hero()), Coins.of(2750))
        val expected = Coins.of(2749)

        // When
        val actual = state.after(DndEvent.GoldSpent(Coins.of(1))).gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending nothing leaves the purse`() {
        // Given
        val state = DndState(listOf(hero()), Coins.of(2749))
        val expected = Coins.of(2749)

        // When
        val actual = state.after(DndEvent.GoldSpent(Coins.None)).gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending more than the purse holds empties it`() {
        // Given
        val state = DndState(listOf(hero()), Coins.of(2749))
        val expected = Coins.None

        // When
        val actual = state.after(DndEvent.GoldSpent(gold(100))).gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending from an empty purse leaves it empty`() {
        // Given
        val state = DndState(listOf(hero()))
        val expected = Coins.None

        // When
        val actual = state.after(DndEvent.GoldSpent(gold(5))).gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending gold leaves the creatures as they were`() {
        // Given
        val state = DndState(listOf(hero(hp = 4), foe()), gold(30))
        val expected = listOf(hero(hp = 4), foe())

        // When
        val actual = state.after(DndEvent.GoldSpent(gold(5))).actors.values.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an event about a creature leaves the purse`() {
        // Given
        val state = DndState(listOf(hero()), gold(30))
        val expected = gold(30)

        // When
        val actual = state.after(DndEvent.BudgetSpent(HERO, Actor.Budget.Part.Action), damaged(HERO, 3)).gold

        // Then
        assertEquals(expected, actual)
    }
}
