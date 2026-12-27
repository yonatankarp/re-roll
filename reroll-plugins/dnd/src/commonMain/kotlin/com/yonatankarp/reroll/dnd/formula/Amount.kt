package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * How much of something an effect gives: dice rolled, a bonus worked out from the creature, or both added up, and never
 * less than [least] in all when there is one, as a heal of a die plus a modifier "minimum of 1".
 */
class Amount(private val rolled: Rolled?, private val bonus: Formula?, private val least: Int? = null) {
    init {
        require(rolled != null || bonus != null) { "An amount rolls dice, adds a bonus, or both" }
        require(least == null || least >= 0) { "An amount's least is 0 or more, not $least" }
    }

    /** The same dice with [more] added to its bonus, and the same least. */
    fun adding(more: Formula): Amount = Amount(rolled, bonus?.plus(more) ?: more, least)

    /**
     * The dice rolled and the bonus added, at least [least]. [times] multiplies the dice, as a critical hit does, never
     * the bonus, and the least holds after it.
     */
    fun roll(numbers: Numbers, dice: Dice, times: Int): Int {
        require(times >= 1) { "Dice are rolled at least once over, not $times times" }
        return atLeast((rolled?.roll(numbers, dice, times) ?: 0) + (bonus?.evaluate(numbers) ?: 0))
    }

    /**
     * Twice what it comes to on average, so it stays a whole number: each die counts its middle face, half of one more
     * than its sides, and the bonus is added in full. shortcut: the least floors the average, not each roll, so an amount
     * with one is weighed a little low; work it out roll by roll if a judge needs it exact.
     */
    fun doubledAverage(numbers: Numbers): Int =
        maxOf((rolled?.doubledAverage(numbers) ?: 0) + 2 * (bonus?.evaluate(numbers) ?: 0), 2 * (least ?: 0))

    /** What it comes to on average for the creature with [numbers], its dice rolled [times] over, never its bonus. */
    fun averageAt(numbers: Numbers, times: Int): Double =
        maxOf((rolled?.averageAt(numbers, times) ?: 0.0) + (bonus?.evaluate(numbers) ?: 0), (least ?: 0).toDouble())

    private fun atLeast(total: Int): Int = if (least == null) total else maxOf(total, least)

    /** The dice it rolls for the creature with [numbers]: none when it rolls none, as when its scaling number counts none. */
    fun diceFor(numbers: Numbers): DiceExpression? = rolled?.diceFor(numbers)

    /** The bonus it adds for the creature with [numbers]: 0 when it adds none. */
    fun bonusFor(numbers: Numbers): Int = bonus?.evaluate(numbers) ?: 0

    /** The dice an amount rolls; with [countFrom], as many dice as that scaling number says, when the creature has it. */
    class Rolled(private val expression: DiceExpression, private val countFrom: ScalingKey?) {
        internal fun roll(numbers: Numbers, dice: Dice, times: Int): Int = diceFor(numbers)?.roll(dice, times) ?: 0

        internal fun doubledAverage(numbers: Numbers): Int = diceFor(numbers)?.let { it.count * (it.die.sides + 1) } ?: 0

        /** What its dice come to on average for the creature with [numbers], rolled [times] over. */
        internal fun averageAt(numbers: Numbers, times: Int): Double =
            diceFor(numbers)?.let { it.count * times * (it.die.sides + 1) / 2.0 } ?: 0.0

        /** The dice rolled for the creature with [numbers]; none when its scaling number counts fewer than one. */
        internal fun diceFor(numbers: Numbers): DiceExpression? {
            val count = countFrom?.let(numbers::scaling) ?: expression.count
            return if (count < 1) null else DiceExpression(count, expression.die)
        }
    }
}
