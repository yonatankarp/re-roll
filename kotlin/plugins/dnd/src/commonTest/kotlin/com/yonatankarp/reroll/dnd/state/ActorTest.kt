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
        val actual = assertFailsWith<IllegalArgumentException> { hero(hp = -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no hit points and the largest are kept`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { hero(hp = it).hp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points are never below 0`() {
        // Given
        val expected = "Temporary Hit Points can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { hero(tempHp = -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no temporary hit points and the largest are kept`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { aDyingHero(tempHp = it).tempHp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an actor with hit points and temporary hit points both below 0 is refused for its hit points`() {
        // Given
        val expected = "Hit Points can't be -3"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { hero(hp = -3, tempHp = -2) }.message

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
        val actual = table.map { (successes, _) ->
            assertFailsWith<IllegalArgumentException> { Actor.DeathSaves(successes, 0) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no successes and three are kept`() {
        // Given
        val table = listOf(0, 3)
        val expected = table

        // When
        val actual = table.map { Actor.DeathSaves(it, 0).successes }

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
        val actual = table.map { (failures, _) ->
            assertFailsWith<IllegalArgumentException> { Actor.DeathSaves(0, failures) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no failures and three are kept`() {
        // Given
        val table = listOf(0, 3)
        val expected = table

        // When
        val actual = table.map { Actor.DeathSaves(0, it).failures }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `death saves with both counts out of range are refused for the successes`() {
        // Given
        val expected = "Death save successes are 0 to 3, not 4"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Actor.DeathSaves(4, -1) }.message

        // Then
        assertEquals(expected, actual)
    }
}
