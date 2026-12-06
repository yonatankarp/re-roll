package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ActorTest {
    private class Row(val actor: Actor, val expected: Boolean)

    @Test
    fun `an actor is down at 0 hit points and not with any left`() {
        // Given
        val table = listOf(
            Row(aDyingFighter(), expected = true),
            Row(aFighterAt(hp = 1), expected = false),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { it.actor.isDown }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying fighter is dead at three failed death saves and not before`() {
        // Given
        val table = listOf(
            Row(aDyingFighter(failures = 2), expected = false),
            Row(aDeadFighter(), expected = true),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { it.actor.isDead }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with hit points left is not dead whatever its death saves`() {
        // Given
        val fighter = aFighterAt(hp = 1, failures = 3)
        val expected = false

        // When
        val actual = fighter.isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin is dead at 0 hit points with no failed death save`() {
        // Given
        val table = listOf(
            Row(aGoblinAt(hp = 0), expected = true),
            Row(aGoblinAt(hp = 1), expected = false),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { it.actor.isDead }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying fighter is stable at three successes while it has fewer than three failures`() {
        // Given
        val table = listOf(
            Row(aDyingFighter(successes = 2), expected = false),
            Row(aStableFighter(failures = 2), expected = true),
            Row(aDeadFighter(successes = 3), expected = false),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { it.actor.isStable }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with hit points left is not stable whatever its successes`() {
        // Given
        val fighter = aFighterAt(hp = 1, successes = 3)
        val expected = false

        // When
        val actual = fighter.isStable

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at 0 hit points is never stable`() {
        // Given
        val goblin = aGoblinAt(hp = 0, successes = 3)
        val expected = false

        // When
        val actual = goblin.isStable

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit points are never below 0`() {
        // Given
        val expected = "Hit Points can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aFighterAt(hp = -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no hit points and the largest there are are kept`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { aFighterAt(hp = it).hp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points are never below 0`() {
        // Given
        val expected = "Temporary Hit Points can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aFighterAt(hp = 5, tempHp = -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no temporary hit points and the largest there are are kept`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { aFighterAt(hp = 0, tempHp = it).tempHp }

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
            assertFailsWith<IllegalArgumentException> { Actor.DeathSaves(count, 0) }.message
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
        val actual = table.map { (count, _) ->
            assertFailsWith<IllegalArgumentException> { Actor.DeathSaves(0, count) }.message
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
}
