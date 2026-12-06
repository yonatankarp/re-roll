package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d10.ts (isDown, isDead and isStable over side,
// Hit Points 0 and 1, and 0, 2 and 3 successes and failures).
class ActorTest {
    private class Status(
        val side: Actor.Side,
        val hp: Int,
        val successes: Int,
        val failures: Int,
        val expected: Triple<Boolean, Boolean, Boolean>,
    )

    @Test
    fun anActorIsDownDeadOrStableByItsSideHitPointsAndDeathSaves() {
        // Given
        val table = listOf(
            Status(Actor.Side.Party, 0, 0, 0, Triple(true, false, false)),
            Status(Actor.Side.Party, 0, 0, 2, Triple(true, false, false)),
            Status(Actor.Side.Party, 0, 0, 3, Triple(true, true, false)),
            Status(Actor.Side.Party, 0, 2, 0, Triple(true, false, false)),
            Status(Actor.Side.Party, 0, 2, 2, Triple(true, false, false)),
            Status(Actor.Side.Party, 0, 2, 3, Triple(true, true, false)),
            Status(Actor.Side.Party, 0, 3, 0, Triple(true, false, true)),
            Status(Actor.Side.Party, 0, 3, 2, Triple(true, false, true)),
            Status(Actor.Side.Party, 0, 3, 3, Triple(true, true, false)),
            Status(Actor.Side.Party, 1, 0, 0, Triple(false, false, false)),
            Status(Actor.Side.Party, 1, 0, 2, Triple(false, false, false)),
            Status(Actor.Side.Party, 1, 0, 3, Triple(false, false, false)),
            Status(Actor.Side.Party, 1, 2, 0, Triple(false, false, false)),
            Status(Actor.Side.Party, 1, 2, 2, Triple(false, false, false)),
            Status(Actor.Side.Party, 1, 2, 3, Triple(false, false, false)),
            Status(Actor.Side.Party, 1, 3, 0, Triple(false, false, false)),
            Status(Actor.Side.Party, 1, 3, 2, Triple(false, false, false)),
            Status(Actor.Side.Party, 1, 3, 3, Triple(false, false, false)),
            Status(Actor.Side.Enemy, 0, 0, 0, Triple(true, true, false)),
            Status(Actor.Side.Enemy, 0, 0, 2, Triple(true, true, false)),
            Status(Actor.Side.Enemy, 0, 0, 3, Triple(true, true, false)),
            Status(Actor.Side.Enemy, 0, 2, 0, Triple(true, true, false)),
            Status(Actor.Side.Enemy, 0, 2, 2, Triple(true, true, false)),
            Status(Actor.Side.Enemy, 0, 2, 3, Triple(true, true, false)),
            Status(Actor.Side.Enemy, 0, 3, 0, Triple(true, true, false)),
            Status(Actor.Side.Enemy, 0, 3, 2, Triple(true, true, false)),
            Status(Actor.Side.Enemy, 0, 3, 3, Triple(true, true, false)),
            Status(Actor.Side.Enemy, 1, 0, 0, Triple(false, false, false)),
            Status(Actor.Side.Enemy, 1, 0, 2, Triple(false, false, false)),
            Status(Actor.Side.Enemy, 1, 0, 3, Triple(false, false, false)),
            Status(Actor.Side.Enemy, 1, 2, 0, Triple(false, false, false)),
            Status(Actor.Side.Enemy, 1, 2, 2, Triple(false, false, false)),
            Status(Actor.Side.Enemy, 1, 2, 3, Triple(false, false, false)),
            Status(Actor.Side.Enemy, 1, 3, 0, Triple(false, false, false)),
            Status(Actor.Side.Enemy, 1, 3, 2, Triple(false, false, false)),
            Status(Actor.Side.Enemy, 1, 3, 3, Triple(false, false, false)),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            val actor = actor(side = row.side, hp = row.hp, successes = row.successes, failures = row.failures)
            Triple(actor.isDown, actor.isDead, actor.isStable)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun hitPointsAndTemporaryHitPointsAreNeverBelowZero() {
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
    fun theSmallestAndLargestHitPointsAreKept() {
        // Given
        val table = listOf(0 to 0, Int.MAX_VALUE to Int.MAX_VALUE, 0 to Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { (hp, tempHp) -> actor(hp = hp, tempHp = tempHp).let { it.hp to it.tempHp } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun deathSavesAreZeroToThreeOfEach() {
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
    fun noneAndThreeOfEachAreDeathSaves() {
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
