package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.treasure.Coins
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The surprise the story sets is kept in the run until the next fight begins.

class SurpriseSetTest {
    @Test
    fun `the side the story caught unaware is kept for the next fight`() {
        // Given
        val expected = Actor.Side.Enemy

        // When
        val actual = DndState(listOf(hero())).apply(DndEvent.SurpriseSet(Actor.Side.Enemy)).surprise

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a later surprise replaces an earlier one`() {
        // Given
        val expected = Actor.Side.Party

        // When
        val actual = DndState(listOf(hero())).apply(DndEvent.SurpriseSet(Actor.Side.Enemy))
            .apply(DndEvent.SurpriseSet(Actor.Side.Party)).surprise

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without a surprise neither side is caught unaware`() {
        // Given
        val expected = null

        // When
        val actual = DndState(listOf(hero())).surprise

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with a surprise set differs from the same run without one`() {
        // Given
        val expected = DndState(listOf(hero()))

        // When
        val actual = expected.apply(DndEvent.SurpriseSet(Actor.Side.Party))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a gold change keeps the surprise`() {
        // Given
        val expected = Actor.Side.Party
        val surprised = DndState(listOf(hero()), gold = Coins.of(500))
            .apply(DndEvent.SurpriseSet(Actor.Side.Party))

        // When
        val actual = surprised.apply(DndEvent.GoldSpent(Coins.of(100))).surprise

        // Then
        assertEquals(expected, actual)
    }
}
