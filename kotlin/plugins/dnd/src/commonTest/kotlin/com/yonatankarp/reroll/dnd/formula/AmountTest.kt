package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.cleric3
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.defense
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.divineOrder
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.divineSpark
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.fighter3
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.goblinScimitar
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.preserveLife
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.secondWind
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.wizard3
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d5.ts (rollAmount over AmountSchema).
class AmountTest {
    private class Rolled(
        val label: String,
        val amount: Amount,
        val numbers: Numbers,
        val times: Int,
        val expected: List<String>,
    )

    private val sneak = Amount(Amount.Rolled(DiceExpression.of("2d6"), ScalingKey.of("sneakAttackD6")), null)
    private val threeD4 = Amount(Amount.Rolled(DiceExpression.of("3d4"), null), null)
    private val weak = Amount(
        Amount.Rolled(DiceExpression.of("1d6"), null),
        Formula(0, listOf(Formula.Term.AbilityMod(Ability.Strength)), null),
    )
    private val fourDice = FakeNumbers(scaling = mapOf(ScalingKey.of("sneakAttackD6") to 4))
    private val feeble = FakeNumbers(abilities = abilityScores(strength = 3))

    private fun sparkOf(dice: Int) =
        FakeNumbers(abilities = abilityScores(wisdom = 17), scaling = mapOf(ScalingKey.of("divineSpark") to dice))

    @Test
    fun aSeedGivesTheTotalsTheTypeScriptGameGives() {
        // Given: for seeds roll-0 to roll-19, "the total/how many dice were drawn"
        val table = listOf(
            Rolled(
                "second-wind 1d10+fighter (fighter3)", secondWind, fighter3, times = 1,
                expected = listOf(
                    "4/1", "4/1", "7/1", "8/1", "13/1", "12/1", "13/1", "10/1", "6/1", "6/1",
                    "12/1", "10/1", "12/1", "6/1", "10/1", "11/1", "4/1", "9/1", "10/1", "9/1",
                ),
            ),
            Rolled(
                "second-wind 1d10+fighter (fighter3)", secondWind, fighter3, times = 2,
                expected = listOf(
                    "6/2", "8/2", "10/2", "10/2", "23/2", "16/2", "15/2", "14/2", "8/2", "15/2",
                    "14/2", "16/2", "22/2", "11/2", "13/2", "21/2", "5/2", "19/2", "13/2", "16/2",
                ),
            ),
            Rolled(
                "goblin 1d6+2", goblinScimitar, fighter3, times = 1,
                expected = listOf(
                    "3/1", "5/1", "4/1", "7/1", "4/1", "5/1", "4/1", "5/1", "7/1", "5/1",
                    "7/1", "7/1", "7/1", "5/1", "5/1", "4/1", "3/1", "6/1", "5/1", "6/1",
                ),
            ),
            Rolled(
                "goblin 1d6+2", goblinScimitar, fighter3, times = 2,
                expected = listOf(
                    "7/2", "11/2", "9/2", "9/2", "8/2", "7/2", "6/2", "11/2", "11/2", "6/2",
                    "13/2", "13/2", "11/2", "8/2", "8/2", "8/2", "4/2", "8/2", "10/2", "11/2",
                ),
            ),
            Rolled(
                "divine-spark 1d8 key 1 +wis (cleric3)", divineSpark, cleric3, times = 1,
                expected = listOf(
                    "8/1", "8/1", "7/1", "10/1", "7/1", "10/1", "11/1", "4/1", "6/1", "10/1",
                    "4/1", "6/1", "10/1", "8/1", "8/1", "5/1", "6/1", "7/1", "8/1", "5/1",
                ),
            ),
            Rolled(
                "divine-spark 1d8 key 1 +wis (cleric3)", divineSpark, cleric3, times = 2,
                expected = listOf(
                    "16/2", "14/2", "12/2", "14/2", "15/2", "12/2", "13/2", "8/2", "14/2", "15/2",
                    "12/2", "10/2", "18/2", "13/2", "9/2", "11/2", "7/2", "9/2", "9/2", "10/2",
                ),
            ),
            Rolled(
                "divine-spark key absent (fighter3)", divineSpark, fighter3, times = 1,
                expected = listOf(
                    "6/1", "6/1", "5/1", "8/1", "5/1", "8/1", "9/1", "2/1", "4/1", "8/1",
                    "2/1", "4/1", "8/1", "6/1", "6/1", "3/1", "4/1", "5/1", "6/1", "3/1",
                ),
            ),
            Rolled(
                "divine-spark key absent (fighter3)", divineSpark, fighter3, times = 2,
                expected = listOf(
                    "14/2", "12/2", "10/2", "12/2", "13/2", "10/2", "11/2", "6/2", "12/2", "13/2",
                    "10/2", "8/2", "16/2", "11/2", "7/2", "9/2", "5/2", "7/2", "7/2", "8/2",
                ),
            ),
            Rolled(
                "divine-spark key 2", divineSpark, sparkOf(2), times = 1,
                expected = listOf(
                    "16/2", "14/2", "12/2", "14/2", "15/2", "12/2", "13/2", "8/2", "14/2", "15/2",
                    "12/2", "10/2", "18/2", "13/2", "9/2", "11/2", "7/2", "9/2", "9/2", "10/2",
                ),
            ),
            Rolled(
                "divine-spark key 2", divineSpark, sparkOf(2), times = 2,
                expected = listOf(
                    "23/4", "23/4", "16/4", "24/4", "23/4", "24/4", "24/4", "13/4", "24/4", "30/4",
                    "21/4", "19/4", "31/4", "20/4", "16/4", "15/4", "13/4", "23/4", "15/4", "15/4",
                ),
            ),
            Rolled(
                "divine-spark key 3", divineSpark, sparkOf(3), times = 1,
                expected = listOf(
                    "21/3", "15/3", "15/3", "22/3", "17/3", "16/3", "18/3", "10/3", "18/3", "22/3",
                    "20/3", "12/3", "26/3", "14/3", "14/3", "13/3", "10/3", "17/3", "11/3", "11/3",
                ),
            ),
            Rolled(
                "divine-spark key 3", divineSpark, sparkOf(3), times = 2,
                expected = listOf(
                    "25/6", "32/6", "24/6", "33/6", "32/6", "32/6", "34/6", "19/6", "36/6", "38/6",
                    "33/6", "34/6", "43/6", "30/6", "23/6", "26/6", "17/6", "30/6", "24/6", "26/6",
                ),
            ),
            Rolled(
                "divine-spark key 0", divineSpark, sparkOf(0), times = 1,
                expected = listOf(
                    "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0",
                    "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0",
                ),
            ),
            Rolled(
                "divine-spark key 0", divineSpark, sparkOf(0), times = 2,
                expected = listOf(
                    "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0",
                    "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0",
                ),
            ),
            Rolled(
                "divine-spark key -1", divineSpark, sparkOf(-1), times = 1,
                expected = listOf(
                    "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0",
                    "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0",
                ),
            ),
            Rolled(
                "divine-spark key -1", divineSpark, sparkOf(-1), times = 2,
                expected = listOf(
                    "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0",
                    "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0", "3/0",
                ),
            ),
            Rolled(
                "2d6 key 4 no bonus", sneak, fourDice, times = 1,
                expected = listOf(
                    "12/4", "18/4", "9/4", "11/4", "12/4", "15/4", "9/4", "18/4", "17/4", "13/4",
                    "16/4", "16/4", "18/4", "11/4", "15/4", "14/4", "8/4", "12/4", "16/4", "18/4",
                ),
            ),
            Rolled(
                "2d6 key 4 no bonus", sneak, fourDice, times = 2,
                expected = listOf(
                    "27/8", "34/8", "27/8", "23/8", "30/8", "22/8", "28/8", "34/8", "35/8", "26/8",
                    "28/8", "29/8", "38/8", "26/8", "32/8", "25/8", "13/8", "22/8", "36/8", "31/8",
                ),
            ),
            Rolled(
                "3d4 no key no bonus", threeD4, fighter3, times = 1,
                expected = listOf(
                    "6/3", "4/3", "8/3", "11/3", "10/3", "9/3", "7/3", "7/3", "11/3", "7/3",
                    "9/3", "9/3", "11/3", "3/3", "3/3", "6/3", "7/3", "10/3", "4/3", "4/3",
                ),
            ),
            Rolled(
                "3d4 no key no bonus", threeD4, fighter3, times = 2,
                expected = listOf(
                    "10/6", "13/6", "13/6", "18/6", "17/6", "17/6", "11/6", "16/6", "17/6", "15/6",
                    "18/6", "19/6", "16/6", "11/6", "8/6", "11/6", "14/6", "19/6", "13/6", "15/6",
                ),
            ),
            Rolled(
                "1d6 negative bonus", weak, feeble, times = 1,
                expected = listOf(
                    "-3/1", "-1/1", "-2/1", "1/1", "-2/1", "-1/1", "-2/1", "-1/1", "1/1", "-1/1",
                    "1/1", "1/1", "1/1", "-1/1", "-1/1", "-2/1", "-3/1", "0/1", "-1/1", "0/1",
                ),
            ),
            Rolled(
                "1d6 negative bonus", weak, feeble, times = 2,
                expected = listOf(
                    "1/2", "5/2", "3/2", "3/2", "2/2", "1/2", "0/2", "5/2", "5/2", "0/2",
                    "7/2", "7/2", "5/2", "2/2", "2/2", "2/2", "-2/2", "2/2", "4/2", "5/2",
                ),
            ),
            Rolled(
                "preserve-life bonus only (cleric3)", preserveLife, cleric3, times = 1,
                expected = listOf(
                    "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0",
                    "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0",
                ),
            ),
            Rolled(
                "preserve-life bonus only (cleric3)", preserveLife, cleric3, times = 2,
                expected = listOf(
                    "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0",
                    "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0", "15/0",
                ),
            ),
            Rolled(
                "divine-order bonus only min 1 (wizard3)", divineOrder, wizard3, times = 1,
                expected = listOf(
                    "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0",
                    "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0",
                ),
            ),
            Rolled(
                "divine-order bonus only min 1 (wizard3)", divineOrder, wizard3, times = 2,
                expected = listOf(
                    "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0",
                    "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0",
                ),
            ),
            Rolled(
                "defense base 1", defense, fighter3, times = 1,
                expected = listOf(
                    "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0",
                    "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0",
                ),
            ),
            Rolled(
                "defense base 1", defense, fighter3, times = 2,
                expected = listOf(
                    "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0",
                    "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0", "1/0",
                ),
            ),
        )
        val expected = table.map { it.label to it.expected }

        // When
        val actual = table.map { row ->
            row.label to List(row.expected.size) { seed ->
                val dice = SeededDice(RngState.fromSeed("roll-$seed"))
                val total = row.amount.roll(row.numbers, dice, row.times)
                "$total/${dice.rolls.size}"
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aScaledCountRollsThatManyOfTheDiceSidesOneAfterAnother() {
        // Given: Divine Spark with three dice, twice over, on the seed roll-3, each draw as sides to face
        val dice = SeededDice(RngState.fromSeed("roll-3"))
        val expectedTotal = 33
        val expectedDraws = listOf(8 to 7, 8 to 4, 8 to 8, 8 to 2, 8 to 2, 8 to 7)

        // When
        val actualTotal = divineSpark.roll(sparkOf(3), dice, times = 2)
        val actualDraws = dice.rolls.map { it.below to it.value + 1 }

        // Then
        assertEquals(expectedTotal, actualTotal)
        assertEquals(expectedDraws, actualDraws)
    }

    @Test
    fun scriptedFacesGiveTheTotalsTheTypeScriptGameGives() {
        // Given: the total, then the faces not rolled
        val table = listOf(
            Scripted(goblinScimitar, fighter3, listOf(3, 4), times = 2, expected = 9 to emptyList()),
            Scripted(goblinScimitar, fighter3, listOf(6, 1), times = 1, expected = 8 to listOf(1)),
            Scripted(secondWind, fighter3, listOf(10, 10), times = 2, expected = 23 to emptyList()),
            Scripted(divineSpark, sparkOf(3), listOf(8, 1, 5, 2), times = 1, expected = 17 to listOf(2)),
            Scripted(divineSpark, fighter3, listOf(8, 8), times = 1, expected = 9 to listOf(8)),
            Scripted(preserveLife, cleric3, listOf(4), times = 2, expected = 15 to listOf(4)),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            val dice = ScriptedDice(row.faces)
            row.amount.roll(row.numbers, dice, row.times) to dice.left
        }

        // Then
        assertEquals(expected, actual)
    }

    // The TypeScript game rolls no dice and adds the bonus alone. Nothing in it asks for that, as for D2's roll.
    @Test
    fun rollingNoTimesOverOrFewerIsRefused() {
        // Given: a bonus alone and dice with a bonus
        val table = listOf(
            Triple(preserveLife, 0, "Dice are rolled at least once over, not 0 times"),
            Triple(preserveLife, -1, "Dice are rolled at least once over, not -1 times"),
            Triple(preserveLife, Int.MIN_VALUE, "Dice are rolled at least once over, not -2147483648 times"),
            Triple(goblinScimitar, 0, "Dice are rolled at least once over, not 0 times"),
            Triple(goblinScimitar, -1, "Dice are rolled at least once over, not -1 times"),
        )
        val expected = table.map { (_, _, message) -> message }

        // When
        val actual = table.map { (amount, times, _) ->
            assertFailsWith<IllegalArgumentException> { amount.roll(cleric3, ScriptedDice(listOf(3)), times) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    // The TypeScript game reads an empty amount as 0.
    @Test
    fun anAmountOfNothingCannotBeBuilt() {
        // Given
        val expected = "An amount rolls dice, adds a bonus, or both"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Amount(null, null) }.message

        // Then
        assertEquals(expected, actual)
    }

    private class Scripted(
        val amount: Amount,
        val numbers: Numbers,
        val faces: List<Int>,
        val times: Int,
        val expected: Pair<Int, List<Int>>,
    )
}
