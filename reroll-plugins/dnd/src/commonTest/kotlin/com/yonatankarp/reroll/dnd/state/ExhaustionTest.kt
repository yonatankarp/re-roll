package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ExhaustionTest {
    @Test
    fun `exhaustion rises and falls and stays within none and six levels`() {
        // Given
        val state = DndState(listOf(hero()))
        val changes = listOf(1, 2, -1, -5, 9, 1, -6, 0)
        val expected = listOf(1, 3, 2, 0, 6, 6, 0, 0)

        // When
        val actual = changes.runningFold(state) { now, levels -> now.apply(DndEvent.ExhaustionChanged(HERO, levels)) }
            .drop(1).map { it.actors.getValue(HERO).exhaustion.levels }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the largest change in either direction is kept within none and six levels`() {
        // Given
        val state = DndState(listOf(hero(exhaustion = 3)))
        val expected = listOf(6, 0)

        // When
        val actual = listOf(Int.MAX_VALUE, Int.MIN_VALUE)
            .map { state.apply(DndEvent.ExhaustionChanged(HERO, it)).actors.getValue(HERO).exhaustion.levels }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sixth level of exhaustion kills a creature above 0 hit points`() {
        // Given
        val creature = hero(exhaustion = 5)
        val expected = true

        // When
        val actual = creature.after(DndEvent.ExhaustionChanged(HERO, 1)).isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature above 0 hit points brought back to five levels of exhaustion is not dead`() {
        // Given
        val creature = hero(exhaustion = 6)
        val expected = false

        // When
        val actual = creature.after(DndEvent.ExhaustionChanged(HERO, -1)).isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature exhausted to death drops to 0 with no temporary hit points and three failures`() {
        // Given
        val state = DndState(listOf(hero(hp = 6, tempHp = 4, successes = 2, failures = 1, exhaustion = 6)))
        val expected = hero(hp = 0, failures = 3, exhaustion = 6)

        // When
        val actual = state.apply(DndEvent.ExhaustedToDeath(HERO)).actors.getValue(HERO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy exhausted to death drops to 0 with three failures too`() {
        // Given
        val state = DndState(listOf(foe(exhaustion = 6)))
        val expected = foe(hp = 0, failures = 3, exhaustion = 6)

        // When
        val actual = state.apply(DndEvent.ExhaustedToDeath(FOE)).actors.getValue(FOE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `exhaustion is none to six levels`() {
        // Given
        val levels = listOf(-1, 0, 6, 7, Int.MIN_VALUE, Int.MAX_VALUE)
        val expected = listOf(null, 0, 6, null, null, null)

        // When
        val actual = levels.map { Actor.Exhaustion.parse(it)?.levels }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking outright for exhaustion that cannot be fails`() {
        // Given
        val expected = "Exhaustion is 0 to 6, not 7"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Actor.Exhaustion.of(7) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member at six levels and 0 hit points is dead with fewer than three failures`() {
        // Given
        val spent = hero(hp = 0, failures = 1, exhaustion = 6)
        val expected = true

        // When
        val actual = spent.isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dying of exhaustion keeps the levels the creature had`() {
        // Given
        val creature = hero(exhaustion = 3)
        val expected = 3

        // When
        val actual = creature.after(DndEvent.ExhaustedToDeath(HERO)).exhaustion.levels

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level of exhaustion leaves a dying creature's death saves`() {
        // Given
        val creature = aDyingHero(successes = 1, failures = 2).copy(exhaustion = Actor.Exhaustion.of(2))
        val expected = aDyingHero(successes = 1, failures = 2).copy(exhaustion = Actor.Exhaustion.of(3))

        // When
        val actual = creature.after(DndEvent.ExhaustionChanged(HERO, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `reaching the sixth level leaves the hit points as they were`() {
        // Given
        val creature = hero(exhaustion = 5)
        val expected = 10

        // When
        val actual = creature.after(DndEvent.ExhaustionChanged(HERO, 1)).hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy above 0 hit points at six levels is dead`() {
        // Given
        val spent = foe(exhaustion = 6)
        val expected = true

        // When
        val actual = spent.isDead

        // Then
        assertEquals(expected, actual)
    }
}
