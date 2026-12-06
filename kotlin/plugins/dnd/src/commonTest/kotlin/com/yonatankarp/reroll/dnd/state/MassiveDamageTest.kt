package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class MassiveDamageTest {
    @Test
    fun `massive damage on a party member is three failures`() {
        // Given
        val creature = hero(hp = 5)
        val expected = aHeroDeadOfFailures()

        // When
        val actual = creature.after(damaged(HERO, 30, massive = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage on an enemy is three failures too`() {
        // Given
        val creature = foe()
        val expected = foe(hp = 0, failures = 3)

        // When
        val actual = creature.after(damaged(FOE, 30, massive = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage leaves three failures even above 0 hit points`() {
        // Given
        val creature = hero(hp = 20)
        val expected = hero(hp = 17, failures = 3)

        // When
        val actual = creature.after(damaged(HERO, 3, massive = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage on a dying creature keeps its successes`() {
        // Given
        val creature = aDyingHero(successes = 2, failures = 1)
        val expected = aHeroDeadOfFailures(successes = 2)

        // When
        val actual = creature.after(damaged(HERO, 2, critical = true, massive = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage on a stable creature takes its successes too`() {
        // Given
        val creature = aStableHero()
        val expected = aHeroDeadOfFailures()

        // When
        val actual = creature.after(damaged(HERO, 1, massive = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage the temporary hit points take in full still fails three death saves`() {
        // Given
        val creature = hero(tempHp = 5)
        val expected = hero(tempHp = 2, failures = 3)

        // When
        val actual = creature.after(damaged(HERO, 3, massive = true))

        // Then
        assertEquals(expected, actual)
    }
}
