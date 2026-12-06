package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d2.ts and oracle-dnd-d2-die.ts (DiceSchema, rollDiceNotation).
class DiceExpressionTest {
    private class Rolled(val text: String, val times: Int, val expected: List<String>)

    @Test
    fun readsACountOfDiceAndWhichDieTheyAre() {
        // Given
        val table = listOf(
            "1d4" to DiceExpression(1, Die.D4),
            "1d6" to DiceExpression(1, Die.D6),
            "1d8" to DiceExpression(1, Die.D8),
            "1d10" to DiceExpression(1, Die.D10),
            "1d12" to DiceExpression(1, Die.D12),
            "1d20" to DiceExpression(1, Die.D20),
            "1d100" to DiceExpression(1, Die.D100),
            "2d6" to DiceExpression(2, Die.D6),
            "10d10" to DiceExpression(10, Die.D10),
            "100d100" to DiceExpression(100, Die.D100),
            "3d8" to DiceExpression(3, Die.D8),
            "12d12" to DiceExpression(12, Die.D12),
            "2147483647d4" to DiceExpression(2147483647, Die.D4),
        )
        val expected = table.map { (_, expression) -> expression }

        // When
        val actual = table.map { (text, _) -> DiceExpression.parse(text) }

        // Then
        assertEquals<List<DiceExpression?>>(expected, actual)
    }

    @Test
    fun refusesAnythingElse() {
        // Given
        val refused = listOf(
            "0d6", "1d0", "d6", "1d", "01d6", "1d06", "1d6+1", "1D6", " 1d6", "1d6 ", "1d6\n", "", "d", "1d6d6",
            "-1d6", "1.5d6", "١d6", "1١d6", "1d6١", "2 d6",
        )
        val expected = refused.map<String, DiceExpression?> { null }

        // When
        val actual = refused.map(DiceExpression::parse)

        // Then
        assertEquals(expected, actual)
    }

    // The TypeScript game takes these, having no largest number. Here a count or sides is an Int.
    @Test
    fun refusesMoreDiceOrSidesThanAnIntHolds() {
        // Given
        val refused = listOf("2147483648d6", "1d2147483648")
        val expected = refused.map<String, DiceExpression?> { null }

        // When
        val actual = refused.map(DiceExpression::parse)

        // Then
        assertEquals(expected, actual)
    }

    // The TypeScript game takes every one of these (oracle-dnd-d2-die.ts). Here a die is one of the seven the rules roll.
    @Test
    fun refusesADieTheRulesDoNotRoll() {
        // Given: below the smallest die, between two, above the largest
        val refused = listOf(
            "1d1", "1d2", "1d3", "1d5", "1d7", "1d9", "1d11", "1d13", "1d19", "1d21", "1d40", "1d60", "1d99", "1d101",
            "1d377", "1d1000", "1d2147483647",
        )
        val expected = refused.map<String, DiceExpression?> { null }

        // When
        val actual = refused.map(DiceExpression::parse)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun askingOutrightForDiceThatCannotBeReadOrRolledFails() {
        // Given
        val texts = listOf("1d3", "d6", "1d7", "1d377")
        val expected = listOf(
            "\"1d3\" must look like 2d6, with a die the rules roll",
            "\"d6\" must look like 2d6, with a die the rules roll",
            "\"1d7\" must look like 2d6, with a die the rules roll",
            "\"1d377\" must look like 2d6, with a die the rules roll",
        )

        // When
        val actual = texts.map { text -> assertFailsWith<IllegalArgumentException> { DiceExpression.of(text) }.message }

        // Then
        assertEquals<List<String?>>(expected, actual)
    }

    @Test
    fun noDiceAtAllCannotBeBuilt() {
        // Given
        val expected = "Dice come at least one at a time, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DiceExpression(0, Die.D6) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aSeedGivesTheTotalsTheTypeScriptGameGives() {
        // Given: for seeds roll-0 to roll-19, "the total/how many dice were drawn"
        val table = listOf(
            Rolled(
                "1d6", times = 1,
                expected = listOf(
                    "1/1", "3/1", "2/1", "5/1", "2/1", "3/1", "2/1", "3/1", "5/1", "3/1", "5/1", "5/1", "5/1", "3/1",
                    "3/1", "2/1", "1/1", "4/1", "3/1", "4/1",
                ),
            ),
            Rolled(
                "1d6", times = 2,
                expected = listOf(
                    "5/2", "9/2", "7/2", "7/2", "6/2", "5/2", "4/2", "9/2", "9/2", "4/2", "11/2", "11/2", "9/2", "6/2",
                    "6/2", "6/2", "2/2", "6/2", "8/2", "9/2",
                ),
            ),
            Rolled(
                "1d6", times = 3,
                expected = listOf(
                    "6/3", "12/3", "8/3", "9/3", "10/3", "9/3", "7/3", "13/3", "11/3", "7/3", "13/3", "15/3", "13/3",
                    "7/3", "11/3", "10/3", "7/3", "10/3", "10/3", "14/3",
                ),
            ),
            Rolled(
                "2d6", times = 1,
                expected = listOf(
                    "5/2", "9/2", "7/2", "7/2", "6/2", "5/2", "4/2", "9/2", "9/2", "4/2", "11/2", "11/2", "9/2", "6/2",
                    "6/2", "6/2", "2/2", "6/2", "8/2", "9/2",
                ),
            ),
            Rolled(
                "2d6", times = 2,
                expected = listOf(
                    "12/4", "18/4", "9/4", "11/4", "12/4", "15/4", "9/4", "18/4", "17/4", "13/4", "16/4", "16/4",
                    "18/4", "11/4", "15/4", "14/4", "8/4", "12/4", "16/4", "18/4",
                ),
            ),
            Rolled(
                "2d6", times = 3,
                expected = listOf(
                    "18/6", "27/6", "19/6", "20/6", "21/6", "19/6", "17/6", "24/6", "27/6", "21/6", "24/6", "19/6",
                    "28/6", "19/6", "22/6", "19/6", "10/6", "19/6", "27/6", "25/6",
                ),
            ),
            Rolled(
                "3d10", times = 1,
                expected = listOf(
                    "4/3", "8/3", "10/3", "9/3", "22/3", "17/3", "21/3", "17/3", "13/3", "17/3", "17/3", "15/3", "27/3",
                    "17/3", "17/3", "28/3", "3/3", "18/3", "18/3", "14/3",
                ),
            ),
            Rolled(
                "3d10", times = 2,
                expected = listOf(
                    "12/6", "21/6", "31/6", "28/6", "35/6", "29/6", "39/6", "32/6", "31/6", "35/6", "32/6", "37/6",
                    "44/6", "39/6", "30/6", "45/6", "22/6", "37/6", "35/6", "29/6",
                ),
            ),
            Rolled(
                "3d10", times = 3,
                expected = listOf(
                    "25/9", "39/9", "45/9", "41/9", "59/9", "45/9", "66/9", "52/9", "48/9", "53/9", "47/9", "62/9",
                    "60/9", "50/9", "47/9", "53/9", "32/9", "51/9", "51/9", "49/9",
                ),
            ),
            Rolled(
                "8d6", times = 1,
                expected = listOf(
                    "27/8", "34/8", "27/8", "23/8", "30/8", "22/8", "28/8", "34/8", "35/8", "26/8", "28/8", "29/8",
                    "38/8", "26/8", "32/8", "25/8", "13/8", "22/8", "36/8", "31/8",
                ),
            ),
            Rolled(
                "8d6", times = 2,
                expected = listOf(
                    "54/16", "59/16", "58/16", "59/16", "58/16", "44/16", "52/16", "61/16", "69/16", "57/16", "55/16",
                    "57/16", "64/16", "55/16", "60/16", "54/16", "37/16", "48/16", "62/16", "64/16",
                ),
            ),
            Rolled(
                "8d6", times = 3,
                expected = listOf(
                    "80/24", "83/24", "89/24", "87/24", "87/24", "80/24", "89/24", "94/24", "105/24", "89/24", "82/24",
                    "80/24", "79/24", "81/24", "84/24", "73/24", "68/24", "76/24", "84/24", "92/24",
                ),
            ),
            Rolled(
                "1d20", times = 1,
                expected = listOf(
                    "1/1", "1/1", "4/1", "15/1", "20/1", "19/1", "20/1", "17/1", "3/1", "3/1", "9/1", "7/1", "19/1",
                    "13/1", "17/1", "18/1", "11/1", "16/1", "17/1", "6/1",
                ),
            ),
            Rolled(
                "1d20", times = 2,
                expected = listOf(
                    "13/2", "15/2", "17/2", "27/2", "40/2", "33/2", "22/2", "21/2", "15/2", "12/2", "21/2", "23/2",
                    "39/2", "18/2", "30/2", "28/2", "12/2", "26/2", "30/2", "23/2",
                ),
            ),
            Rolled(
                "1d20", times = 3,
                expected = listOf(
                    "14/3", "28/3", "20/3", "39/3", "42/3", "37/3", "31/3", "27/3", "23/3", "27/3", "37/3", "25/3",
                    "47/3", "27/3", "47/3", "38/3", "23/3", "38/3", "48/3", "24/3",
                ),
            ),
            Rolled(
                "10d4", times = 1,
                expected = listOf(
                    "18/10", "19/10", "21/10", "32/10", "26/10", "25/10", "21/10", "27/10", "22/10", "22/10", "27/10",
                    "30/10", "29/10", "23/10", "17/10", "18/10", "24/10", "29/10", "25/10", "23/10",
                ),
            ),
            Rolled(
                "10d4", times = 2,
                expected = listOf(
                    "42/20", "42/20", "45/20", "58/20", "47/20", "43/20", "50/20", "47/20", "46/20", "42/20", "56/20",
                    "56/20", "55/20", "49/20", "45/20", "45/20", "56/20", "50/20", "52/20", "44/20",
                ),
            ),
            Rolled(
                "10d4", times = 3,
                expected = listOf(
                    "66/30", "73/30", "68/30", "83/30", "68/30", "67/30", "80/30", "73/30", "76/30", "65/30", "83/30",
                    "76/30", "81/30", "71/30", "75/30", "73/30", "79/30", "75/30", "77/30", "61/30",
                ),
            ),
            Rolled(
                "1d8", times = 1,
                expected = listOf(
                    "5/1", "5/1", "4/1", "7/1", "4/1", "7/1", "8/1", "1/1", "3/1", "7/1", "1/1", "3/1", "7/1", "5/1",
                    "5/1", "2/1", "3/1", "4/1", "5/1", "2/1",
                ),
            ),
            Rolled(
                "1d8", times = 2,
                expected = listOf(
                    "13/2", "11/2", "9/2", "11/2", "12/2", "9/2", "10/2", "5/2", "11/2", "12/2", "9/2", "7/2", "15/2",
                    "10/2", "6/2", "8/2", "4/2", "6/2", "6/2", "7/2",
                ),
            ),
            Rolled(
                "1d8", times = 3,
                expected = listOf(
                    "18/3", "12/3", "12/3", "19/3", "14/3", "13/3", "15/3", "7/3", "15/3", "19/3", "17/3", "9/3",
                    "23/3", "11/3", "11/3", "10/3", "7/3", "14/3", "8/3", "8/3",
                ),
            ),
            Rolled(
                "2d12", times = 1,
                expected = listOf(
                    "5/2", "15/2", "13/2", "19/2", "12/2", "5/2", "10/2", "21/2", "15/2", "4/2", "17/2", "23/2", "15/2",
                    "18/2", "18/2", "12/2", "8/2", "6/2", "14/2", "15/2",
                ),
            ),
            Rolled(
                "2d12", times = 2,
                expected = listOf(
                    "12/4", "36/4", "21/4", "29/4", "24/4", "21/4", "21/4", "42/4", "29/4", "19/4", "34/4", "40/4",
                    "24/4", "29/4", "33/4", "32/4", "26/4", "12/4", "28/4", "24/4",
                ),
            ),
            Rolled(
                "2d12", times = 3,
                expected = listOf(
                    "18/6", "45/6", "37/6", "38/6", "45/6", "25/6", "35/6", "48/6", "45/6", "39/6", "54/6", "55/6",
                    "40/6", "43/6", "40/6", "43/6", "34/6", "31/6", "45/6", "31/6",
                ),
            ),
            Rolled(
                "2d100", times = 1,
                expected = listOf(
                    "173/2", "155/2", "117/2", "127/2", "120/2", "113/2", "122/2", "41/2", "55/2", "112/2", "181/2",
                    "43/2", "139/2", "138/2", "130/2", "88/2", "52/2", "46/2", "30/2", "103/2",
                ),
            ),
            Rolled(
                "2d100", times = 2,
                expected = listOf(
                    "288/4", "280/4", "153/4", "209/4", "176/4", "229/4", "197/4", "154/4", "193/4", "215/4", "254/4",
                    "132/4", "264/4", "217/4", "225/4", "216/4", "138/4", "152/4", "96/4", "200/4",
                ),
            ),
            Rolled(
                "2d100", times = 3,
                expected = listOf(
                    "382/6", "381/6", "341/6", "278/6", "265/6", "309/6", "299/6", "232/6", "281/6", "275/6", "422/6",
                    "227/6", "364/6", "339/6", "300/6", "295/6", "262/6", "167/6", "285/6", "299/6",
                ),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            List(row.expected.size) { seed ->
                val dice = SeededDice(RngState.fromSeed("roll-$seed"))
                val total = DiceExpression.of(row.text).roll(dice, row.times)
                "$total/${dice.rolls.size}"
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun rollingDrawsOneDieAfterAnotherAndAddsThemUp() {
        // Given: 3d6 twice over on the seed "draws", each draw as sides to face
        val dice = SeededDice(RngState.fromSeed("draws"))
        val expectedTotal = 22
        val expectedDraws = listOf(6 to 3, 6 to 5, 6 to 3, 6 to 3, 6 to 4, 6 to 4)

        // When
        val actualTotal = DiceExpression(3, Die.D6).roll(dice, times = 2)
        val actualDraws = dice.rolls.map { it.below to it.value + 1 }

        // Then
        assertEquals(expectedTotal, actualTotal)
        assertEquals(expectedDraws, actualDraws)
    }

    @Test
    fun eachOfTheSevenDiceIsDrawnWithItsOwnNumberOfSides() {
        // Given: two of each die on the seed "draws", as the total then each draw as sides to face
        val table = listOf(
            Die.D4 to (4 to listOf(4 to 3, 4 to 1)),
            Die.D6 to (8 to listOf(6 to 3, 6 to 5)),
            Die.D8 to (8 to listOf(8 to 7, 8 to 1)),
            Die.D10 to (10 to listOf(10 to 1, 10 to 9)),
            Die.D12 to (8 to listOf(12 to 3, 12 to 5)),
            Die.D20 to (20 to listOf(20 to 11, 20 to 9)),
            Die.D100 to (140 to listOf(100 to 51, 100 to 89)),
        )
        val expected = table.map { (_, result) -> result }

        // When
        val actual = table.map { (die, _) ->
            val dice = SeededDice(RngState.fromSeed("draws"))
            DiceExpression(2, die).roll(dice, times = 1) to dice.rolls.map { it.below to it.value + 1 }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun rollingTwiceOverDoublesTheDiceNotTheTotal() {
        // Given: 2d6 over the faces 3, 4, 5, 6, 1, as the total then the faces unrolled
        val faces = listOf(3, 4, 5, 6, 1)
        val table = listOf(
            1 to (7 to listOf(5, 6, 1)),
            2 to (18 to listOf(1)),
        )
        val expected = table.map { (_, result) -> result }

        // When
        val actual = table.map { (times, _) ->
            val dice = ScriptedDice(faces)
            DiceExpression(2, Die.D6).roll(dice, times) to dice.left
        }

        // Then
        assertEquals(expected, actual)
    }

    // The TypeScript game would roll every one of them. Here the number of dice rolled is an Int.
    @Test
    fun rollingMoreDiceThanAnIntHoldsIsRefused() {
        // Given
        val dice = ScriptedDice(listOf(1))
        val expected = "4294967294 dice are too many to roll"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            DiceExpression(Int.MAX_VALUE, Die.D4).roll(dice, times = 2)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    // The TypeScript game rolls nothing and gives 0. Nothing in it asks for that.
    @Test
    fun rollingNoTimesOverIsRefused() {
        // Given
        val dice = ScriptedDice(listOf(3))
        val expected = "Dice are rolled at least once over, not 0 times"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DiceExpression(1, Die.D6).roll(dice, times = 0) }.message

        // Then
        assertEquals(expected, actual)
    }
}
