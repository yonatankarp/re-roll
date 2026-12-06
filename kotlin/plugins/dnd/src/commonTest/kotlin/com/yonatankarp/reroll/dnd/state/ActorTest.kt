package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ActorTest {
    @Test
    fun `hit points and temporary hit points are never below zero`() {
        // Given
        val table = listOf(
            Triple(-1, 0, "Hit Points can't be -1"),
            Triple(Int.MIN_VALUE, 0, "Hit Points can't be ${Int.MIN_VALUE}"),
            Triple(5, -1, "Temporary Hit Points can't be -1"),
            Triple(-3, -2, "Hit Points can't be -3"),
        )
        val expected = table.map { it.third }

        // When
        val actual = table.map { (hp, tempHp, _) ->
            assertFailsWith<IllegalArgumentException> { actor(hp = hp, tempHp = tempHp) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the smallest and largest hit points are kept`() {
        // Given
        val table = listOf(0 to 0, Int.MAX_VALUE to Int.MAX_VALUE, 0 to Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { (hp, tempHp) -> actor(hp = hp, tempHp = tempHp).let { it.hp to it.tempHp } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `death saves are zero to three of each`() {
        // Given
        val table = listOf(
            Triple(-1, 0, "Death save successes are 0 to 3, not -1"),
            Triple(4, 0, "Death save successes are 0 to 3, not 4"),
            Triple(0, -1, "Death save failures are 0 to 3, not -1"),
            Triple(0, 4, "Death save failures are 0 to 3, not 4"),
            Triple(Int.MAX_VALUE, Int.MIN_VALUE, "Death save successes are 0 to 3, not ${Int.MAX_VALUE}"),
        )
        val expected = table.map { it.third }

        // When
        val actual = table.map { (successes, failures, _) ->
            assertFailsWith<IllegalArgumentException> { Actor.DeathSaves(successes, failures) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
