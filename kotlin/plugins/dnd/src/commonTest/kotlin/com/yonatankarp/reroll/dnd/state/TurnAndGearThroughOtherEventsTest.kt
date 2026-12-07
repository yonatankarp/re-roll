package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class TurnAndGearThroughOtherEventsTest {
    @Test
    fun `damage leaves what a creature has spent`() {
        // Given
        val creature = hero(spent = spent(HIT_DICE to 2))
        val expected = spent(HIT_DICE to 2)

        // When
        val actual = creature.after(damaged(HERO, 3)).spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage leaves what a creature carries`() {
        // Given
        val creature = hero(inventory = carrying(listOf(LONGSWORD, HEALING_POTION), stowed = listOf(HEALING_POTION)))
        val expected = carrying(listOf(LONGSWORD, HEALING_POTION), stowed = listOf(HEALING_POTION))

        // When
        val actual = creature.after(damaged(HERO, 3)).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage leaves what a creature did once this turn`() {
        // Given
        val creature = hero(usedThisTurn = listOf(mark("attack"), mark("once:sneak-attack"), mark("attack")))
        val expected = listOf(mark("attack"), mark("once:sneak-attack"), mark("attack"))

        // When
        val actual = creature.after(damaged(HERO, 3)).usedThisTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage leaves what a creature has used of its turn`() {
        // Given
        val creature = hero(budget = SPENT_TURN)
        val expected = SPENT_TURN

        // When
        val actual = creature.after(damaged(HERO, 3)).budget

        // Then
        assertEquals(expected, actual)
    }
}
