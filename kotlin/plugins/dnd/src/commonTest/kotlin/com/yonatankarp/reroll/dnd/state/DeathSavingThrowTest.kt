package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class DeathSavingThrowTest {
    @Test
    fun `a death save of 10 succeeds`() {
        // Given
        val fighter = aDyingFighter()
        val expected = aDyingFighter(successes = 1)

        // When
        val actual = fighter.after(aDeathSave(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save of 9 fails once`() {
        // Given
        val fighter = aDyingFighter(successes = 1)
        val expected = aDyingFighter(successes = 1, failures = 1)

        // When
        val actual = fighter.after(aDeathSave(9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second success adds to the first`() {
        // Given
        val fighter = aDyingFighter(successes = 1, failures = 1)
        val expected = aDyingFighter(successes = 2, failures = 1)

        // When
        val actual = fighter.after(aDeathSave(15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a third success makes a dying fighter stable`() {
        // Given
        val fighter = aDyingFighter(successes = 2, failures = 1)
        val expected = aStableFighter(failures = 1)

        // When
        val actual = fighter.after(aDeathSave(counts = 2, total = 12))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a total under 10 fails whatever the d20 counts as`() {
        // Given
        val fighter = aStableFighter(failures = 1)
        val expected = aStableFighter(failures = 2)

        // When
        val actual = fighter.after(aDeathSave(counts = 12, total = 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `successes stop at three`() {
        // Given
        val fighter = aStableFighter()
        val expected = aStableFighter()

        // When
        val actual = fighter.after(aDeathSave(15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 fails twice whatever the total`() {
        // Given
        val fighter = aDyingFighter(successes = 1)
        val expected = aDyingFighter(successes = 1, failures = 2)

        // When
        val actual = fighter.after(aDeathSave(counts = 1, total = 25))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 after two failures kills and failures stop at three`() {
        // Given
        val fighter = aDyingFighter(successes = 1, failures = 2)
        val expected = aDeadFighter(successes = 1)

        // When
        val actual = fighter.after(aDeathSave(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 with no success kills after two failures`() {
        // Given
        val fighter = aDyingFighter(failures = 2)
        val expected = aDeadFighter()

        // When
        val actual = fighter.after(aDeathSave(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 20 brings a dying fighter back at 1 hit point whatever the total`() {
        // Given
        val fighter = aDyingFighter(successes = 2, failures = 2)
        val expected = aFighterAt(hp = 1)

        // When
        val actual = fighter.after(aDeathSave(counts = 20, total = 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 20 brings back even a dead fighter`() {
        // Given
        val fighter = aDeadFighter(successes = 1)
        val expected = aFighterAt(hp = 1)

        // When
        val actual = fighter.after(aDeathSave(counts = 20, total = 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 20 sets a fighter that is up to 1 hit point`() {
        // Given
        val fighter = aFighterAt(hp = 5)
        val expected = aFighterAt(hp = 1)

        // When
        val actual = fighter.after(aDeathSave(20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 20 brings a goblin at 0 hit points back at 1`() {
        // Given
        val goblin = aGoblinAt(hp = 0)
        val expected = aGoblinAt(hp = 1)

        // When
        val actual = goblin.after(aDeathSave(20, by = GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save rolled for a goblin at 0 hit points counts`() {
        // Given
        val goblin = aGoblinAt(hp = 0)
        val expected = aGoblinAt(hp = 0, successes = 1)

        // When
        val actual = goblin.after(aDeathSave(15, by = GOBLIN))

        // Then
        assertEquals(expected, actual)
    }
}
