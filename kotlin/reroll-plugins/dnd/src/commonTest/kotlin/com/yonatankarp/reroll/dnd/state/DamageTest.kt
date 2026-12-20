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
        val actual = creature.hurt(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points that take the damage exactly leave the hit points`() {
        // Given
        val creature = hero(tempHp = 4)
        val expected = hero()

        // When
        val actual = creature.hurt(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage past the temporary hit points comes off the hit points`() {
        // Given
        val creature = hero(tempHp = 2)
        val expected = hero(hp = 8)

        // When
        val actual = creature.hurt(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage changes nothing`() {
        // Given
        val creature = hero(hp = 8)
        val expected = hero(hp = 8)

        // When
        val actual = creature.hurt(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage of exactly the hit points left drops a party member to 0 with no failed death save`() {
        // Given
        val creature = hero(hp = 1)
        val expected = aDyingHero()

        // When
        val actual = creature.hurt(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage past the hit points left stops at 0`() {
        // Given
        val creature = hero(hp = 4)
        val expected = aDyingHero()

        // When
        val actual = creature.hurt(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the largest damage takes every temporary hit point and every hit point`() {
        // Given
        val creature = hero(tempHp = 3)
        val expected = aDyingHero()

        // When
        val actual = creature.hurt(Int.MAX_VALUE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy dropped to 0 fails no death save`() {
        // Given
        val creature = foe()
        val expected = foe(hp = 0)

        // When
        val actual = creature.hurt(7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member with three failures is dead when damage drops it to 0`() {
        // Given
        val creature = hero(hp = 17, failures = 3)
        val expected = aHeroDeadOfFailures()

        // When
        val actual = creature.hurt(17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage on a party member is three failures`() {
        // Given
        val creature = hero(hp = 5)
        val expected = aHeroDeadOfFailures()

        // When
        val actual = creature.hurt(30, massive = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage on an enemy is three failures too`() {
        // Given
        val creature = foe()
        val expected = foe(hp = 0, failures = 3)

        // When
        val actual = creature.hurt(30, massive = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage leaves three failures even above 0 hit points`() {
        // Given
        val creature = hero(hp = 20)
        val expected = hero(hp = 17, failures = 3)

        // When
        val actual = creature.hurt(3, massive = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage the temporary hit points take in full still fails three death saves`() {
        // Given
        val creature = hero(tempHp = 5)
        val expected = hero(tempHp = 2, failures = 3)

        // When
        val actual = creature.hurt(3, massive = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage on a dying creature keeps its successes`() {
        // Given
        val creature = aDyingHero(successes = 2, failures = 1)
        val expected = aHeroDeadOfFailures(successes = 2)

        // When
        val actual = creature.hurt(2, critical = true, massive = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage on a stable creature takes its successes too`() {
        // Given
        val creature = aStableHero()
        val expected = aHeroDeadOfFailures()

        // When
        val actual = creature.hurt(1, massive = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage that carries the death saves it left leaves them`() {
        // Given
        val creature = aDyingHero()
        val expected = aDyingHero(failures = 2)

        // When
        val actual = creature.after(DndEvent.Damaged(HERO, 1, critical = true, massive = false, deathSaves = Actor.DeathSaves(0, 2)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage that carries no death saves leaves them as they were`() {
        // Given
        val creature = aDyingHero(failures = 1)
        val expected = aDyingHero(failures = 1)

        // When
        val actual = creature.after(damaged(HERO, 1, critical = true))

        // Then
        assertEquals(expected, actual)
    }
}
