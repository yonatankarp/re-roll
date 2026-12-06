package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class DamageWhileDownTest {
    @Test
    fun `damage to a dying fighter fails a death save`() {
        // Given
        val fighter = aDyingFighter()
        val expected = aDyingFighter(failures = 1)

        // When
        val actual = fighter.after(damage(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second hit on a dying fighter fails a second death save`() {
        // Given
        val fighter = aDyingFighter(failures = 1)
        val expected = aDyingFighter(failures = 2)

        // When
        val actual = fighter.after(damage(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit on a dying fighter fails two death saves`() {
        // Given
        val fighter = aDyingFighter(failures = 1)
        val expected = aDeadFighter()

        // When
        val actual = fighter.after(aCriticalHit(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `failed death saves stop at three when a dead fighter is hit again`() {
        // Given
        val fighter = aDeadFighter()
        val expected = aDeadFighter()

        // When
        val actual = fighter.after(damage(5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `failed death saves stop at three when a dead fighter takes a critical hit`() {
        // Given
        val fighter = aDeadFighter()
        val expected = aDeadFighter()

        // When
        val actual = fighter.after(aCriticalHit(5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead fighter hit again keeps its three successes and three failures`() {
        // Given
        val fighter = aDeadFighter(successes = 3)
        val expected = aDeadFighter(successes = 3)

        // When
        val actual = fighter.after(damage(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage to a dying fighter fails no death save`() {
        // Given
        val fighter = aDyingFighter()
        val expected = aDyingFighter()

        // When
        val actual = fighter.after(damage(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit of no damage fails no death save`() {
        // Given
        val fighter = aDyingFighter()
        val expected = aDyingFighter()

        // When
        val actual = fighter.after(aCriticalHit(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit the temporary hit points take fails no death save`() {
        // Given
        val fighter = aDyingFighter(tempHp = 3)
        val expected = aDyingFighter(tempHp = 1)

        // When
        val actual = fighter.after(aCriticalHit(2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage past the temporary hit points of a dying fighter fails a death save`() {
        // Given
        val fighter = aDyingFighter(tempHp = 1)
        val expected = aDyingFighter(failures = 1)

        // When
        val actual = fighter.after(damage(2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage leaves a stable fighter stable`() {
        // Given
        val fighter = aStableFighter()
        val expected = aStableFighter()

        // When
        val actual = fighter.after(damage(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage the temporary hit points take leaves a stable fighter stable`() {
        // Given
        val fighter = aStableFighter(tempHp = 4)
        val expected = aStableFighter()

        // When
        val actual = fighter.after(damage(4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage to a stable fighter starts its death saves again with one failure`() {
        // Given
        val fighter = aStableFighter()
        val expected = aDyingFighter(failures = 1)

        // When
        val actual = fighter.after(damage(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit on a stable fighter starts its death saves again with two failures`() {
        // Given
        val fighter = aStableFighter()
        val expected = aDyingFighter(failures = 2)

        // When
        val actual = fighter.after(aCriticalHit(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stable fighter that had failed a death save starts again from the hit alone`() {
        // Given
        val fighter = aStableFighter(failures = 1)
        val expected = aDyingFighter(failures = 1)

        // When
        val actual = fighter.after(damage(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stable fighter that had failed two death saves starts again from the critical hit alone`() {
        // Given
        val fighter = aStableFighter(failures = 2)
        val expected = aDyingFighter(failures = 2)

        // When
        val actual = fighter.after(aCriticalHit(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at 0 hit points takes no failed death save from a critical hit`() {
        // Given
        val goblin = aGoblinAt(hp = 0)
        val expected = aGoblinAt(hp = 0)

        // When
        val actual = goblin.after(aCriticalHit(3, to = GOBLIN))

        // Then
        assertEquals(expected, actual)
    }
}
