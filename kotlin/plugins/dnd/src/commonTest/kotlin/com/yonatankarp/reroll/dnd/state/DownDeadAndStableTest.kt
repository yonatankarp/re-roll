package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class DownDeadAndStableTest {
    @Test
    fun `a party member at 0 hit points is down but not dead or stable`() {
        // Given
        val creature = aDyingHero(successes = 2, failures = 2)
        val expected = listOf(true, false, false)

        // When
        val actual = listOf(creature.isDown, creature.isDead, creature.isStable)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member with three failures is dead`() {
        // Given
        val creature = aDyingHero(failures = 3)
        val expected = listOf(true, true, false)

        // When
        val actual = listOf(creature.isDown, creature.isDead, creature.isStable)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member with three successes is stable`() {
        // Given
        val creature = aStableHero(failures = 2)
        val expected = listOf(true, false, true)

        // When
        val actual = listOf(creature.isDown, creature.isDead, creature.isStable)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member with three of each is dead and not stable`() {
        // Given
        val creature = aDyingHero(successes = 3, failures = 3)
        val expected = listOf(true, true, false)

        // When
        val actual = listOf(creature.isDown, creature.isDead, creature.isStable)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy at 0 hit points is dead and never stable`() {
        // Given
        val creature = foe(hp = 0, successes = 3)
        val expected = listOf(true, true, false)

        // When
        val actual = listOf(creature.isDown, creature.isDead, creature.isStable)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature above 0 hit points is not down dead or stable whatever its death saves`() {
        // Given
        val creature = hero(hp = 1, successes = 3, failures = 3)
        val expected = listOf(false, false, false)

        // When
        val actual = listOf(creature.isDown, creature.isDead, creature.isStable)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy above 0 hit points is alive`() {
        // Given
        val creature = foe(hp = 1)
        val expected = listOf(false, false, false)

        // When
        val actual = listOf(creature.isDown, creature.isDead, creature.isStable)

        // Then
        assertEquals(expected, actual)
    }
}
