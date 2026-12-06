package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class DamageTest {
    @Test
    fun `temporary hit points take damage first`() {
        // Given
        val creature = hero(tempHp = 5)
        val expected = hero(tempHp = 2)

        // When
        val actual = creature.after(damaged(HERO, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage past the temporary hit points comes off the hit points`() {
        // Given
        val creature = hero(tempHp = 2)
        val expected = hero(hp = 8)

        // When
        val actual = creature.after(damaged(HERO, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the largest damage takes every temporary hit point and every hit point`() {
        // Given
        val creature = hero(tempHp = 3)
        val expected = aDyingHero()

        // When
        val actual = creature.after(damaged(HERO, Int.MAX_VALUE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit on a dying party member fails two death saves and can kill it`() {
        // Given
        val creature = aDyingHero(failures = 1)
        val expected = aDyingHero(failures = 3)

        // When
        val actual = creature.after(damaged(HERO, 1, critical = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage on a dying party member fails nothing even on a critical hit`() {
        // Given
        val creature = aDyingHero()
        val expected = aDyingHero()

        // When
        val actual = creature.after(damaged(HERO, 0, critical = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage its temporary hit points take fails no death save`() {
        // Given
        val creature = aDyingHero(tempHp = 3)
        val expected = aDyingHero(tempHp = 1)

        // When
        val actual = creature.after(damaged(HERO, 2, critical = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage past a dying creature's temporary hit points fails a death save`() {
        // Given
        val creature = aDyingHero(tempHp = 1)
        val expected = aDyingHero(failures = 1)

        // When
        val actual = creature.after(damaged(HERO, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `failures from hits stop at three`() {
        // Given
        val creature = aDyingHero(failures = 2)
        val expected = aDyingHero(failures = 3)

        // When
        val actual = creature.after(damaged(HERO, 5, critical = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit on a dying enemy fails no death save`() {
        // Given
        val creature = foe(hp = 0)
        val expected = foe(hp = 0)

        // When
        val actual = creature.after(damaged(FOE, 3, critical = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage on a party member is three failures`() {
        // Given
        val creature = hero(hp = 5)
        val expected = aDyingHero(failures = 3)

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
        val expected = aDyingHero(successes = 2, failures = 3)

        // When
        val actual = creature.after(damaged(HERO, 2, critical = true, massive = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit on a stable creature starts its death saves again from that hit`() {
        // Given
        val creature = aStableHero()
        val expected = aDyingHero(failures = 1)

        // When
        val actual = creature.after(damaged(HERO, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit on a stable creature starts again from two failures`() {
        // Given
        val creature = aStableHero()
        val expected = aDyingHero(failures = 2)

        // When
        val actual = creature.after(damaged(HERO, 1, critical = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit on a stable creature with a failure starts again from the hit alone`() {
        // Given
        val creature = aStableHero(failures = 1)
        val expected = aDyingHero(failures = 1)

        // When
        val actual = creature.after(damaged(HERO, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit on a stable creature with two failures starts again from two`() {
        // Given
        val creature = aStableHero(failures = 2)
        val expected = aDyingHero(failures = 2)

        // When
        val actual = creature.after(damaged(HERO, 1, critical = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage on a stable creature takes its successes too`() {
        // Given
        val creature = aStableHero()
        val expected = aDyingHero(failures = 3)

        // When
        val actual = creature.after(damaged(HERO, 1, massive = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage its temporary hit points take leaves a stable creature stable`() {
        // Given
        val creature = aStableHero(tempHp = 4)
        val expected = aStableHero()

        // When
        val actual = creature.after(damaged(HERO, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage leaves a stable creature stable`() {
        // Given
        val creature = aStableHero()
        val expected = aStableHero()

        // When
        val actual = creature.after(damaged(HERO, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit on a creature dead of three failures keeps its successes`() {
        // Given
        val creature = aDyingHero(successes = 3, failures = 3)
        val expected = aDyingHero(successes = 3, failures = 3)

        // When
        val actual = creature.after(damaged(HERO, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dropping to 0 fails no death save but the next hit does`() {
        // Given
        val creature = hero(hp = 1)
        val expected = aDyingHero(failures = 1)

        // When
        val actual = creature.after(damaged(HERO, 1), damaged(HERO, 1))

        // Then
        assertEquals(expected, actual)
    }
}
