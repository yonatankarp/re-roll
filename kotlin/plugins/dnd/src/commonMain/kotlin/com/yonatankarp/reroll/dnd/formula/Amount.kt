package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.kernel.dice.Dice

/** How much of something an effect gives: dice rolled, a bonus worked out from the creature, or both added up. */
class Amount(private val rolled: Rolled?, private val bonus: Formula?) {
    init {
        require(rolled != null || bonus != null) { "An amount rolls dice, adds a bonus, or both" }
    }

    /** The dice rolled and the bonus added. [times] multiplies the dice, as a critical hit does, never the bonus. */
    fun roll(numbers: Numbers, dice: Dice, times: Int): Int {
        require(times >= 1) { "Dice are rolled at least once over, not $times times" }
        return (rolled?.roll(numbers, dice, times) ?: 0) + (bonus?.evaluate(numbers) ?: 0)
    }

    /**
     * Twice what it comes to on average, so it stays a whole number: each die counts its middle face, half of one more
     * than its sides, and the bonus is added in full.
     */
    fun doubledAverage(numbers: Numbers): Int =
        (rolled?.doubledAverage(numbers) ?: 0) + 2 * (bonus?.evaluate(numbers) ?: 0)

    /** The dice an amount rolls; with [countFrom], as many dice as that scaling number says, when the creature has it. */
    class Rolled(private val expression: DiceExpression, private val countFrom: ScalingKey?) {
        internal fun roll(numbers: Numbers, dice: Dice, times: Int): Int {
            val count = countFrom?.let(numbers::scaling) ?: expression.count
            return if (count < 1) 0 else DiceExpression(count, expression.die).roll(dice, times)
        }

        internal fun doubledAverage(numbers: Numbers): Int {
            val count = countFrom?.let(numbers::scaling) ?: expression.count
            return if (count < 1) 0 else count * (expression.die.sides + 1)
        }
    }
}
