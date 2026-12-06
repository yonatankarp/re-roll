package com.yonatankarp.reroll.kernel.dice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DiceTest {
    private fun state(a: UInt, b: UInt, c: UInt, d: UInt) = RngState(a.toInt(), b.toInt(), c.toInt(), d.toInt())

    private class Vector(val seed: String, val start: RngState, val rolls: List<Int>, val end: RngState)

    private val counts = listOf(20, 20, 6, 100, 2, 1500000000, 1500000000, 1500000000, 1500000000, 2147483647, 1, 7, 12)

    // Produced by the TypeScript engine (engine/kernel/dice.ts) rolling `counts` in order. Every seed's end counter
    // is more than 13 past its start, so each vector also passes through the rejected tail at least once.
    private val vectors = listOf(
        Vector(
            "",
            state(2095822801u, 1717264318u, 2684293897u, 1262568328u),
            listOf(11, 3, 1, 49, 0, 31621017, 1411900625, 548170805, 1255559921, 37096647, 0, 2, 2),
            state(1073652579u, 671471359u, 3378342444u, 1262568343u),
        ),
        Vector(
            "re-roll",
            state(1396656913u, 237203215u, 778155743u, 198268546u),
            listOf(14, 18, 5, 95, 0, 1157241477, 240208768, 91450879, 1317579269, 253416004, 0, 5, 3),
            state(3662492991u, 328146214u, 4007572041u, 198268561u),
        ),
        Vector(
            "goblin-ambush#42",
            state(2879552806u, 2805421896u, 1747651225u, 93438437u),
            listOf(3, 2, 5, 21, 0, 1251878265, 378631824, 1424197558, 1078137975, 1247728403, 0, 2, 11),
            state(1760801355u, 16044815u, 3954583365u, 93438457u),
        ),
        Vector(
            "ünïcödé ⚔",
            state(909642508u, 3285864107u, 4111946174u, 3029838023u),
            listOf(2, 10, 2, 88, 0, 182468704, 607517942, 282824630, 1078270053, 1958812235, 0, 6, 3),
            state(1044786087u, 2122530322u, 3229885492u, 3029838039u),
        ),
    )

    @Test
    fun `a seed gives the sequence the typescript engine gives`() {
        // Given
        val expected = vectors.associate { it.seed to Triple(it.start, it.rolls, it.end) }

        // When
        val actual = vectors.associate { vector ->
            val start = RngState.fromSeed(vector.seed)
            val dice = SeededDice(start)
            val rolls = counts.map(dice::below)
            vector.seed to Triple(start, rolls, dice.state)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice resumed from a saved state carry on the same sequence`() {
        // Given
        val whole = SeededDice(RngState.fromSeed("save me"))
        val expected = List(40) { whole.roll(20) }
        val first = SeededDice(RngState.fromSeed("save me"))

        // When
        val before = List(15) { first.roll(20) }
        val resumed = SeededDice(first.state)
        val after = List(25) { resumed.roll(20) }
        val actual = before + after

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `records each roll in order with the range it was rolled in`() {
        // Given
        val dice = SeededDice(RngState.fromSeed("re-roll"))
        // From the "re-roll" vector (oracle-dice-equal.ts): 14, 18, then below(6) is 5, which a d6 shows as 6, then
        // 1, 0 and 5 again: a roll that comes up as an earlier one did is recorded as often as it was rolled.
        val expectedD6 = 6
        val expectedRolls = listOf(
            Dice.Roll(20, 14), Dice.Roll(20, 18), Dice.Roll(6, 5), Dice.Roll(6, 1), Dice.Roll(6, 0), Dice.Roll(6, 5),
        )

        // When
        dice.below(20)
        dice.below(20)
        val actualD6 = dice.roll(6)
        repeat(3) { dice.below(6) }
        val actualRolls = dice.rolls

        // Then
        assertEquals(expectedD6, actualD6)
        assertEquals(expectedRolls, actualRolls)
    }

    @Test
    fun `a die shows every face and nothing else`() {
        // Given
        val dice = SeededDice(RngState.fromSeed("faces"))
        val expected = (1..20).toSet()

        // When
        val actual = List(2000) { dice.roll(20) }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `refuses a die with no faces and draws nothing`() {
        // Given
        val start = RngState.fromSeed("empty")
        val dice = SeededDice(start)
        val expectedRefusals = mapOf(
            0 to "Dice can't roll below 0",
            -1 to "Dice can't roll below -1",
            Int.MIN_VALUE to "Dice can't roll below -2147483648",
        )
        val expectedState = start
        val expectedRolls = emptyList<Dice.Roll>()

        // When
        val actualRefusals = expectedRefusals.keys.associateWith { count ->
            assertFailsWith<IllegalArgumentException> { dice.below(count) }.message
        }
        val actualState = dice.state
        val actualRolls = dice.rolls

        // Then
        assertEquals(expectedRefusals, actualRefusals)
        assertEquals(expectedState, actualState)
        assertEquals(expectedRolls, actualRolls)
    }
}
