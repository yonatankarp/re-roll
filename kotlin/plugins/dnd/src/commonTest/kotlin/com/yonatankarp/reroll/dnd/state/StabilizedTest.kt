package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class StabilizedTest {
    @Test
    fun `stabilising a dying creature makes it stable`() {
        // Given
        val creature = aDyingHero(successes = 1, failures = 2)
        val expected = aStableHero()

        // When
        val actual = creature.after(DndEvent.Stabilized(HERO))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising a creature dead of three failures makes it stable`() {
        // Given
        val creature = aHeroDeadOfFailures()
        val expected = aStableHero()

        // When
        val actual = creature.after(DndEvent.Stabilized(HERO))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising a creature above 0 hit points sets three successes`() {
        // Given
        val creature = hero(hp = 6, failures = 1)
        val expected = hero(hp = 6, successes = 3)

        // When
        val actual = creature.after(DndEvent.Stabilized(HERO))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising an enemy at 0 sets three successes`() {
        // Given
        val creature = foe(hp = 0, failures = 1)
        val expected = foe(hp = 0, successes = 3)

        // When
        val actual = creature.after(DndEvent.Stabilized(FOE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising a creature leaves another as it was`() {
        // Given
        val state = DndState(listOf(aDyingHero(), aFoeWithEverythingToLose()))
        val expected = aFoeWithEverythingToLose()

        // When
        val actual = state.after(DndEvent.Stabilized(HERO)).actors.getValue(FOE)

        // Then
        assertEquals(expected, actual)
    }
}
