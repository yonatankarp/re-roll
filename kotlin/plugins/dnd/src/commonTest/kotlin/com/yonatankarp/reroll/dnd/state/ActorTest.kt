package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ActorTest {
    @Test
    fun `hit points are never below 0`() {
        // Given
        val expected = "Hit Points can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { actor(hp = -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no hit points and the largest there are are kept`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { actor(hp = it).hp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points are never below 0`() {
        // Given
        val expected = "Temporary Hit Points can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { actor(tempHp = -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no temporary hit points and the largest there are are kept`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { actor(tempHp = it).tempHp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `death save successes are 0 to 3`() {
        // Given
        val table = listOf(
            -1 to "Death save successes are 0 to 3, not -1",
            4 to "Death save successes are 0 to 3, not 4",
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (count, _) ->
            assertFailsWith<IllegalArgumentException> { Actor.DeathSaves(successes = count, failures = 0) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `death save failures are 0 to 3`() {
        // Given
        val table = listOf(
            -1 to "Death save failures are 0 to 3, not -1",
            4 to "Death save failures are 0 to 3, not 4",
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (count, _) ->
            assertFailsWith<IllegalArgumentException> { Actor.DeathSaves(successes = 0, failures = count) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
