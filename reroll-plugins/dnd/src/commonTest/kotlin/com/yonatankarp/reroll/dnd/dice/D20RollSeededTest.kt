package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals

class D20RollSeededTest {
    private class Seeded(val edge: Edge, val expected: List<String>)

    @Test
    fun `a seed gives the rolls written down for it`() {
        // Given: for seeds d20-0 to d20-19, "the face that counts/every draw as sides:face"
        val table = listOf(
            Seeded(
                Edge.None,
                expected = listOf(
                    "9/20:9", "5/20:5", "12/20:12", "12/20:12", "7/20:7", "9/20:9", "12/20:12",
                    "7/20:7", "16/20:16", "15/20:15", "17/20:17", "8/20:8", "16/20:16", "2/20:2",
                    "5/20:5", "15/20:15", "6/20:6", "14/20:14", "9/20:9", "18/20:18",
                ),
            ),
            Seeded(
                Edge.Advantage,
                expected = listOf(
                    "15/20:9,20:15", "10/20:5,20:10", "12/20:12,20:5", "14/20:12,20:14",
                    "14/20:7,20:14", "9/20:9,20:4", "12/20:12,20:9", "7/20:7,20:3",
                    "16/20:16,20:11", "15/20:15,20:15", "17/20:17,20:14", "19/20:8,20:19",
                    "16/20:16,20:4", "15/20:2,20:15", "16/20:5,20:16", "15/20:15,20:2",
                    "7/20:6,20:7", "14/20:14,20:11", "14/20:9,20:14", "18/20:18,20:6",
                ),
            ),
            Seeded(
                Edge.Disadvantage,
                expected = listOf(
                    "9/20:9,20:15", "5/20:5,20:10", "5/20:12,20:5", "12/20:12,20:14",
                    "7/20:7,20:14", "4/20:9,20:4", "9/20:12,20:9", "3/20:7,20:3",
                    "11/20:16,20:11", "15/20:15,20:15", "14/20:17,20:14", "8/20:8,20:19",
                    "4/20:16,20:4", "2/20:2,20:15", "5/20:5,20:16", "2/20:15,20:2",
                    "6/20:6,20:7", "11/20:14,20:11", "9/20:9,20:14", "6/20:18,20:6",
                ),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            List(row.expected.size) { seed ->
                val dice = SeededDice(RngState.fromSeed("d20-$seed"))
                val natural = dice.d20(row.edge)
                val draws = dice.rolls.joinToString(",") { "${it.below}:${it.value + 1}" }
                "$natural/$draws"
            }
        }

        // Then
        assertEquals(expected, actual)
    }
}
