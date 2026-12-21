package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class DownDeadAndStableTest {
    @Test
    fun `a party member at 0 hit points is down`() {
        // Given
        val creature = aDyingHero(successes = 2, failures = 2)
        val expected = true

        // When
        val actual = creature.isDown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature above 0 hit points is not down`() {
        // Given
        val creature = hero(hp = 1)
        val expected = false

        // When
        val actual = creature.isDown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying party member with two failures is not dead`() {
        // Given
        val creature = aDyingHero(successes = 2, failures = 2)
        val expected = false

        // When
        val actual = creature.isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member with three failures is dead`() {
        // Given
        val creature = aHeroDeadOfFailures()
        val expected = true

        // When
        val actual = creature.isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member with three of each is dead`() {
        // Given
        val creature = aHeroDeadOfFailures(successes = 3)
        val expected = true

        // When
        val actual = creature.isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member above 0 hit points is not dead whatever its failures`() {
        // Given
        val creature = hero(hp = 1, successes = 3, failures = 3)
        val expected = false

        // When
        val actual = creature.isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy at 0 hit points is dead with no failure`() {
        // Given
        val creature = foe(hp = 0)
        val expected = true

        // When
        val actual = creature.isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy at 0 hit points is dead whatever its successes`() {
        // Given
        val creature = foe(hp = 0, successes = 3)
        val expected = true

        // When
        val actual = creature.isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy above 0 hit points is not dead`() {
        // Given
        val creature = foe(hp = 1)
        val expected = false

        // When
        val actual = creature.isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying party member with two successes is not stable`() {
        // Given
        val creature = aDyingHero(successes = 2, failures = 2)
        val expected = false

        // When
        val actual = creature.isStable

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member with three successes and two failures is stable`() {
        // Given
        val creature = aStableHero(failures = 2)
        val expected = true

        // When
        val actual = creature.isStable

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member with three of each is not stable`() {
        // Given
        val creature = aHeroDeadOfFailures(successes = 3)
        val expected = false

        // When
        val actual = creature.isStable

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member above 0 hit points is not stable whatever its successes`() {
        // Given
        val creature = hero(hp = 1, successes = 3)
        val expected = false

        // When
        val actual = creature.isStable

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy at 0 hit points is never stable`() {
        // Given
        val creature = foe(hp = 0, successes = 3)
        val expected = false

        // When
        val actual = creature.isStable

        // Then
        assertEquals(expected, actual)
    }
}
