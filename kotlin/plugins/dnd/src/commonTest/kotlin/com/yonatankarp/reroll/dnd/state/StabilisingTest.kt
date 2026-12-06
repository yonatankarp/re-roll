package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class StabilisingTest {
    @Test
    fun `a dying fighter made stable has three successes`() {
        // Given
        val fighter = aDyingFighter()
        val expected = aStableFighter()

        // When
        val actual = fighter.after(stabilising())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising clears the failed death saves`() {
        // Given
        val fighter = aDyingFighter(successes = 1, failures = 2)
        val expected = aStableFighter()

        // When
        val actual = fighter.after(stabilising())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising a dead fighter makes it stable`() {
        // Given
        val fighter = aDeadFighter()
        val expected = aStableFighter()

        // When
        val actual = fighter.after(stabilising())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising a fighter that is up gives it three successes and no failure`() {
        // Given
        val fighter = aFighterAt(hp = 6, failures = 1)
        val expected = aFighterAt(hp = 6, successes = 3)

        // When
        val actual = fighter.after(stabilising())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising a goblin at 0 hit points gives it three successes and no failure`() {
        // Given
        val goblin = aGoblinAt(hp = 0, failures = 1)
        val expected = aGoblinAt(hp = 0, successes = 3)

        // When
        val actual = goblin.after(stabilising(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }
}
