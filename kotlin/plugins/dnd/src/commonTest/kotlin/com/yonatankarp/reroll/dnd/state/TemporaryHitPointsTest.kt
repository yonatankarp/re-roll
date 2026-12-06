package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class TemporaryHitPointsTest {
    @Test
    fun `temporary hit points are gained`() {
        // Given
        val fighter = aFighterAt(hp = 10)
        val expected = aFighterAt(hp = 10, tempHp = 5)

        // When
        val actual = fighter.after(temporaryHitPoints(5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fewer temporary hit points than those held are not taken`() {
        // Given
        val fighter = aFighterAt(hp = 10, tempHp = 5)
        val expected = aFighterAt(hp = 10, tempHp = 5)

        // When
        val actual = fighter.after(temporaryHitPoints(3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more temporary hit points than those held replace them and are not added`() {
        // Given
        val fighter = aFighterAt(hp = 10, tempHp = 5)
        val expected = aFighterAt(hp = 10, tempHp = 8)

        // When
        val actual = fighter.after(temporaryHitPoints(8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no temporary hit points leave those held`() {
        // Given
        val fighter = aFighterAt(hp = 10, tempHp = 8)
        val expected = aFighterAt(hp = 10, tempHp = 8)

        // When
        val actual = fighter.after(temporaryHitPoints(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as many temporary hit points as those held are not added`() {
        // Given
        val fighter = aFighterAt(hp = 10, tempHp = 8)
        val expected = aFighterAt(hp = 10, tempHp = 8)

        // When
        val actual = fighter.after(temporaryHitPoints(8))

        // Then
        assertEquals(expected, actual)
    }
}
