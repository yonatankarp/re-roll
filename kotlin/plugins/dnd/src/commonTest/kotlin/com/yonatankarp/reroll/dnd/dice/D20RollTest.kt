package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d2.ts (rollD20), which printed both tables.
class D20RollTest {
    private class Row(
        val advantage: Boolean,
        val disadvantage: Boolean,
        val rerollOnes: Boolean,
        val thirdDie: Boolean,
        val faces: List<Int>,
        val expectedNatural: Int,
        val expectedRolls: List<Int>,
        val expectedLeft: List<Int>,
    )

    private class Seeded(val edge: Edge, val rerollOnes: Boolean, val thirdDie: Boolean, val expected: List<String>)

    @Test
    fun theDiceFallInOrderAndTheOneThatCountsIsTheHighestOrLowestOrOnly() {
        // Given: the flags, the faces the dice will show, then the die that counts, the dice rolled, the faces unrolled
        val table = listOf(
            Row(false, false, false, false, listOf(7, 20), 7, listOf(7), listOf(20)),
            Row(true, true, false, false, listOf(7, 20), 7, listOf(7), listOf(20)),
            Row(true, true, false, true, listOf(7, 20, 3), 7, listOf(7), listOf(20, 3)),
            Row(true, false, false, false, listOf(7, 20, 3), 20, listOf(7, 20), listOf(3)),
            Row(true, false, false, false, listOf(20, 7, 3), 20, listOf(20, 7), listOf(3)),
            Row(false, true, false, false, listOf(7, 20, 3), 7, listOf(7, 20), listOf(3)),
            Row(false, true, false, false, listOf(20, 7, 3), 7, listOf(20, 7), listOf(3)),
            Row(true, false, false, true, listOf(7, 3, 20, 9), 20, listOf(7, 3, 20), listOf(9)),
            Row(true, false, false, true, listOf(7, 20, 3, 9), 20, listOf(7, 20, 3), listOf(9)),
            Row(true, false, false, true, listOf(20, 7, 3, 9), 20, listOf(20, 7, 3), listOf(9)),
            Row(false, true, false, true, listOf(7, 20, 3, 9), 7, listOf(7, 20), listOf(3, 9)),
            Row(false, false, false, true, listOf(7, 20, 3, 9), 7, listOf(7), listOf(20, 3, 9)),
            Row(false, false, false, false, listOf(1, 20), 1, listOf(1), listOf(20)),
            Row(false, false, true, false, listOf(1, 20), 20, listOf(20), emptyList()),
            Row(false, false, true, false, listOf(1, 1, 20), 1, listOf(1), listOf(20)),
            Row(false, false, true, false, listOf(2, 20), 2, listOf(2), listOf(20)),
            Row(true, false, true, false, listOf(1, 5, 1, 9, 20), 9, listOf(5, 9), listOf(20)),
            Row(true, false, true, false, listOf(5, 1, 1, 20), 5, listOf(5, 1), listOf(20)),
            Row(false, true, true, false, listOf(1, 5, 1, 9, 20), 5, listOf(5, 9), listOf(20)),
            Row(false, true, true, false, listOf(1, 1, 1, 1, 20), 1, listOf(1, 1), listOf(20)),
            Row(true, false, true, true, listOf(1, 5, 1, 9, 1, 1, 20), 9, listOf(5, 9, 1), listOf(20)),
            Row(true, true, true, true, listOf(1, 5, 1, 9), 5, listOf(5), listOf(1, 9)),
            Row(true, false, false, true, listOf(1, 1, 1, 9), 1, listOf(1, 1, 1), listOf(9)),
        )
        val expected = table.map { Triple(it.expectedNatural, it.expectedRolls, it.expectedLeft) }

        // When
        val actual = table.map { row ->
            val dice = ScriptedDice(row.faces)
            val roll = dice.d20(Edge.of(row.advantage, row.disadvantage), row.rerollOnes, row.thirdDie)
            Triple(roll.natural, roll.rolls, dice.left)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aSeedGivesTheRollsTheTypeScriptGameGives() {
        // Given: for seeds d20-0 to d20-19, "the die that counts/the dice rolled/every draw as sides:face"
        val table = listOf(
            Seeded(
                Edge.None, rerollOnes = false, thirdDie = false,
                expected = listOf(
                    "9/9/20:9", "5/5/20:5", "12/12/20:12", "12/12/20:12", "7/7/20:7", "9/9/20:9", "12/12/20:12",
                    "7/7/20:7", "16/16/20:16", "15/15/20:15", "17/17/20:17", "8/8/20:8", "16/16/20:16", "2/2/20:2",
                    "5/5/20:5", "15/15/20:15", "6/6/20:6", "14/14/20:14", "9/9/20:9", "18/18/20:18",
                ),
            ),
            Seeded(
                Edge.None, rerollOnes = false, thirdDie = true,
                expected = listOf(
                    "9/9/20:9", "5/5/20:5", "12/12/20:12", "12/12/20:12", "7/7/20:7", "9/9/20:9", "12/12/20:12",
                    "7/7/20:7", "16/16/20:16", "15/15/20:15", "17/17/20:17", "8/8/20:8", "16/16/20:16", "2/2/20:2",
                    "5/5/20:5", "15/15/20:15", "6/6/20:6", "14/14/20:14", "9/9/20:9", "18/18/20:18",
                ),
            ),
            Seeded(
                Edge.None, rerollOnes = true, thirdDie = false,
                expected = listOf(
                    "9/9/20:9", "5/5/20:5", "12/12/20:12", "12/12/20:12", "7/7/20:7", "9/9/20:9", "12/12/20:12",
                    "7/7/20:7", "16/16/20:16", "15/15/20:15", "17/17/20:17", "8/8/20:8", "16/16/20:16", "2/2/20:2",
                    "5/5/20:5", "15/15/20:15", "6/6/20:6", "14/14/20:14", "9/9/20:9", "18/18/20:18",
                ),
            ),
            Seeded(
                Edge.None, rerollOnes = true, thirdDie = true,
                expected = listOf(
                    "9/9/20:9", "5/5/20:5", "12/12/20:12", "12/12/20:12", "7/7/20:7", "9/9/20:9", "12/12/20:12",
                    "7/7/20:7", "16/16/20:16", "15/15/20:15", "17/17/20:17", "8/8/20:8", "16/16/20:16", "2/2/20:2",
                    "5/5/20:5", "15/15/20:15", "6/6/20:6", "14/14/20:14", "9/9/20:9", "18/18/20:18",
                ),
            ),
            Seeded(
                Edge.Advantage, rerollOnes = false, thirdDie = false,
                expected = listOf(
                    "15/9,15/20:9,20:15", "10/5,10/20:5,20:10", "12/12,5/20:12,20:5", "14/12,14/20:12,20:14",
                    "14/7,14/20:7,20:14", "9/9,4/20:9,20:4", "12/12,9/20:12,20:9", "7/7,3/20:7,20:3",
                    "16/16,11/20:16,20:11", "15/15,15/20:15,20:15", "17/17,14/20:17,20:14", "19/8,19/20:8,20:19",
                    "16/16,4/20:16,20:4", "15/2,15/20:2,20:15", "16/5,16/20:5,20:16", "15/15,2/20:15,20:2",
                    "7/6,7/20:6,20:7", "14/14,11/20:14,20:11", "14/9,14/20:9,20:14", "18/18,6/20:18,20:6",
                ),
            ),
            Seeded(
                Edge.Advantage, rerollOnes = false, thirdDie = true,
                expected = listOf(
                    "15/9,15,14/20:9,20:15,20:14", "12/5,10,12/20:5,20:10,20:12", "12/12,5,1/20:12,20:5,20:1",
                    "15/12,14,15/20:12,20:14,20:15", "14/7,14,4/20:7,20:14,20:4", "9/9,4,9/20:9,20:4,20:9",
                    "13/12,9,13/20:12,20:9,20:13", "7/7,3,6/20:7,20:3,20:6", "16/16,11,12/20:16,20:11,20:12",
                    "15/15,15,15/20:15,20:15,20:15", "17/17,14,15/20:17,20:14,20:15", "19/8,19,7/20:8,20:19,20:7",
                    "16/16,4,12/20:16,20:4,20:12", "15/2,15,10/20:2,20:15,20:10", "16/5,16,12/20:5,20:16,20:12",
                    "15/15,2,15/20:15,20:2,20:15", "7/6,7,2/20:6,20:7,20:2", "14/14,11,8/20:14,20:11,20:8",
                    "14/9,14,13/20:9,20:14,20:13", "18/18,6,16/20:18,20:6,20:16",
                ),
            ),
            Seeded(
                Edge.Advantage, rerollOnes = true, thirdDie = false,
                expected = listOf(
                    "15/9,15/20:9,20:15", "10/5,10/20:5,20:10", "12/12,5/20:12,20:5", "14/12,14/20:12,20:14",
                    "14/7,14/20:7,20:14", "9/9,4/20:9,20:4", "12/12,9/20:12,20:9", "7/7,3/20:7,20:3",
                    "16/16,11/20:16,20:11", "15/15,15/20:15,20:15", "17/17,14/20:17,20:14", "19/8,19/20:8,20:19",
                    "16/16,4/20:16,20:4", "15/2,15/20:2,20:15", "16/5,16/20:5,20:16", "15/15,2/20:15,20:2",
                    "7/6,7/20:6,20:7", "14/14,11/20:14,20:11", "14/9,14/20:9,20:14", "18/18,6/20:18,20:6",
                ),
            ),
            Seeded(
                Edge.Advantage, rerollOnes = true, thirdDie = true,
                expected = listOf(
                    "15/9,15,14/20:9,20:15,20:14", "12/5,10,12/20:5,20:10,20:12", "12/12,5,12/20:12,20:5,20:1,20:12",
                    "15/12,14,15/20:12,20:14,20:15", "14/7,14,4/20:7,20:14,20:4", "9/9,4,9/20:9,20:4,20:9",
                    "13/12,9,13/20:12,20:9,20:13", "7/7,3,6/20:7,20:3,20:6", "16/16,11,12/20:16,20:11,20:12",
                    "15/15,15,15/20:15,20:15,20:15", "17/17,14,15/20:17,20:14,20:15", "19/8,19,7/20:8,20:19,20:7",
                    "16/16,4,12/20:16,20:4,20:12", "15/2,15,10/20:2,20:15,20:10", "16/5,16,12/20:5,20:16,20:12",
                    "15/15,2,15/20:15,20:2,20:15", "7/6,7,2/20:6,20:7,20:2", "14/14,11,8/20:14,20:11,20:8",
                    "14/9,14,13/20:9,20:14,20:13", "18/18,6,16/20:18,20:6,20:16",
                ),
            ),
            Seeded(
                Edge.Disadvantage, rerollOnes = false, thirdDie = false,
                expected = listOf(
                    "9/9,15/20:9,20:15", "5/5,10/20:5,20:10", "5/12,5/20:12,20:5", "12/12,14/20:12,20:14",
                    "7/7,14/20:7,20:14", "4/9,4/20:9,20:4", "9/12,9/20:12,20:9", "3/7,3/20:7,20:3",
                    "11/16,11/20:16,20:11", "15/15,15/20:15,20:15", "14/17,14/20:17,20:14", "8/8,19/20:8,20:19",
                    "4/16,4/20:16,20:4", "2/2,15/20:2,20:15", "5/5,16/20:5,20:16", "2/15,2/20:15,20:2",
                    "6/6,7/20:6,20:7", "11/14,11/20:14,20:11", "9/9,14/20:9,20:14", "6/18,6/20:18,20:6",
                ),
            ),
            Seeded(
                Edge.Disadvantage, rerollOnes = false, thirdDie = true,
                expected = listOf(
                    "9/9,15/20:9,20:15", "5/5,10/20:5,20:10", "5/12,5/20:12,20:5", "12/12,14/20:12,20:14",
                    "7/7,14/20:7,20:14", "4/9,4/20:9,20:4", "9/12,9/20:12,20:9", "3/7,3/20:7,20:3",
                    "11/16,11/20:16,20:11", "15/15,15/20:15,20:15", "14/17,14/20:17,20:14", "8/8,19/20:8,20:19",
                    "4/16,4/20:16,20:4", "2/2,15/20:2,20:15", "5/5,16/20:5,20:16", "2/15,2/20:15,20:2",
                    "6/6,7/20:6,20:7", "11/14,11/20:14,20:11", "9/9,14/20:9,20:14", "6/18,6/20:18,20:6",
                ),
            ),
            Seeded(
                Edge.Disadvantage, rerollOnes = true, thirdDie = false,
                expected = listOf(
                    "9/9,15/20:9,20:15", "5/5,10/20:5,20:10", "5/12,5/20:12,20:5", "12/12,14/20:12,20:14",
                    "7/7,14/20:7,20:14", "4/9,4/20:9,20:4", "9/12,9/20:12,20:9", "3/7,3/20:7,20:3",
                    "11/16,11/20:16,20:11", "15/15,15/20:15,20:15", "14/17,14/20:17,20:14", "8/8,19/20:8,20:19",
                    "4/16,4/20:16,20:4", "2/2,15/20:2,20:15", "5/5,16/20:5,20:16", "2/15,2/20:15,20:2",
                    "6/6,7/20:6,20:7", "11/14,11/20:14,20:11", "9/9,14/20:9,20:14", "6/18,6/20:18,20:6",
                ),
            ),
            Seeded(
                Edge.Disadvantage, rerollOnes = true, thirdDie = true,
                expected = listOf(
                    "9/9,15/20:9,20:15", "5/5,10/20:5,20:10", "5/12,5/20:12,20:5", "12/12,14/20:12,20:14",
                    "7/7,14/20:7,20:14", "4/9,4/20:9,20:4", "9/12,9/20:12,20:9", "3/7,3/20:7,20:3",
                    "11/16,11/20:16,20:11", "15/15,15/20:15,20:15", "14/17,14/20:17,20:14", "8/8,19/20:8,20:19",
                    "4/16,4/20:16,20:4", "2/2,15/20:2,20:15", "5/5,16/20:5,20:16", "2/15,2/20:15,20:2",
                    "6/6,7/20:6,20:7", "11/14,11/20:14,20:11", "9/9,14/20:9,20:14", "6/18,6/20:18,20:6",
                ),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            List(row.expected.size) { seed ->
                val dice = SeededDice(RngState.fromSeed("d20-$seed"))
                val roll = dice.d20(row.edge, row.rerollOnes, row.thirdDie)
                val draws = dice.rolls.joinToString(",") { "${it.below}:${it.value + 1}" }
                "${roll.natural}/${roll.rolls.joinToString(",")}/$draws"
            }
        }

        // Then
        assertEquals(expected, actual)
    }
}
