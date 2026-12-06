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
            Row(aDyingFighter(), expected = false),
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
            Row(aStableFighter(), expected = true),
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
    fun `hit points and temporary hit points are never below 0`() {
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
            assertFailsWith<IllegalArgumentException> { aFighterAt(hp = hp, tempHp = tempHp) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no hit points and the largest there are are kept`() {
        // Given
        val table = listOf(0 to 0, Int.MAX_VALUE to Int.MAX_VALUE, 0 to Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { (hp, tempHp) -> aFighterAt(hp = hp, tempHp = tempHp).let { it.hp to it.tempHp } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `death saves are 0 to 3 of each`() {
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

    @Test
    fun `none and three of each are death saves`() {
        // Given
        val table = listOf(0 to 0, 3 to 0, 0 to 3, 3 to 3)
        val expected = table

        // When
        val actual = table.map { (successes, failures) ->
            Actor.DeathSaves(successes, failures).let { it.successes to it.failures }
        }

        // Then
        assertEquals(expected, actual)
    }
}
