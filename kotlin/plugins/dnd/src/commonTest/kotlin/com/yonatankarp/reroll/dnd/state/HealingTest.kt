package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HealingTest {
    @Test
    fun `healing a dying fighter brings it back and clears its death saves`() {
        // Given
        val fighter = aDyingFighter(successes = 2, failures = 2)
        val expected = aFighterAt(hp = 3)

        // When
        val actual = fighter.after(healing(3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing by 0 at 0 hit points clears the death saves`() {
        // Given
        val fighter = aDyingFighter(successes = 1, failures = 2)
        val expected = aDyingFighter()

        // When
        val actual = fighter.after(healing(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing adds its amount to the hit points`() {
        // Given
        val fighter = aFighterAt(hp = 4)
        val expected = aFighterAt(hp = 9)

        // When
        val actual = fighter.after(healing(5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing a fighter that is up clears its death saves`() {
        // Given
        val fighter = aFighterAt(hp = 4, successes = 1, failures = 1)
        val expected = aFighterAt(hp = 6)

        // When
        val actual = fighter.after(healing(2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing a stable fighter brings it back with no death saves`() {
        // Given
        val fighter = aStableFighter()
        val expected = aFighterAt(hp = 1)

        // When
        val actual = fighter.after(healing(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing a goblin at 0 hit points brings it back and clears its death saves`() {
        // Given
        val goblin = aGoblinAt(hp = 0, failures = 1)
        val expected = aGoblinAt(hp = 4)

        // When
        val actual = goblin.after(healing(4, to = GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing up to the largest hit points there are is kept`() {
        // Given
        val fighter = aFighterAt(hp = Int.MAX_VALUE - 5)
        val expected = aFighterAt(hp = Int.MAX_VALUE)

        // When
        val actual = fighter.after(healing(5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing past the largest hit points there are fails`() {
        // Given
        val fighter = aFighterAt(hp = Int.MAX_VALUE - 5)
        val expected = "Hit Points can't go past ${Int.MAX_VALUE}"

        // When
        val actual = assertFailsWith<IllegalStateException> { fighter.after(healing(6)) }.message

        // Then
        assertEquals(expected, actual)
    }
}
