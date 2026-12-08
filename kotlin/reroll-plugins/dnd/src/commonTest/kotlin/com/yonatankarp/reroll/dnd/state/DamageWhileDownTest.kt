package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class DamageWhileDownTest {
    @Test
    fun `a hit on a dying party member fails a death save`() {
        // Given
        val creature = aDyingHero()
        val expected = aDyingHero(failures = 1)

        // When
        val actual = creature.after(damaged(HERO, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second hit on a dying party member fails a second death save`() {
        // Given
        val creature = aDyingHero(failures = 1)
        val expected = aDyingHero(failures = 2)

        // When
        val actual = creature.after(damaged(HERO, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit on a dying party member fails two death saves and can kill it`() {
        // Given
        val creature = aDyingHero(failures = 1)
        val expected = aHeroDeadOfFailures()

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
        val expected = aHeroDeadOfFailures()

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
        val creature = aHeroDeadOfFailures(successes = 3)
        val expected = aHeroDeadOfFailures(successes = 3)

        // When
        val actual = creature.after(damaged(HERO, 1))

        // Then
        assertEquals(expected, actual)
    }
}
