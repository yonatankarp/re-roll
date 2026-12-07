package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A class's, species' or feat's feature, as far as the rules read it: its [name], what it does all the time, the
 * [uses] it counts, if any, what using it on a turn does, if it can be used, and the [variants] a character picks one
 * of, as Divine Order's Protector or Thaumaturge. A character has a feature once, however many times it is granted.
 */
class Feature(
    val id: Id,
    val name: String,
    passives: List<Passive>,
    val uses: Uses?,
    val activation: Activation?,
    variants: List<Variant> = emptyList(),
) {
    val passives: List<Passive> = passives.toList()

    val variants: List<Variant> = variants.toList()

    /**
     * What the feature does all the time with the variants [picked] among its own joined in, or with none of its own
     * picked, its first: its own passives, then each variant's in the order the feature lists them.
     */
    fun passivesWith(picked: Collection<Variant>): List<Passive> {
        val chosen = variants.filter { it in picked }.ifEmpty { variants.take(1) }
        return passives + chosen.flatMap { it.passives }
    }

    /** One of the ways a feature can be taken, as Divine Order's Thaumaturge: what it does all the time. */
    class Variant(passives: List<Passive>) {
        val passives: List<Passive> = passives.toList()
    }

    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }

    /**
     * The uses a feature counts in its [pool], as Second Wind's: at most [most] of them, worked out from the creature,
     * and given back as each rest of [recharges] ends.
     */
    class Uses(val pool: Pool, private val most: Formula, recharges: Map<Rest, Recharge>) {
        val recharges: Map<Rest, Recharge> = recharges.toMap()

        /** How many uses the creature whose [numbers] these are has between rests. */
        fun most(numbers: Numbers): Int = most.evaluate(numbers)

        /** What a rest gives back: one use, as Second Wind's Short Rest, or all of them. */
        enum class Recharge { One, All }
    }

    /**
     * Using a feature on a turn: the part of the turn it takes, and what it does. It spends one of the feature's uses,
     * when the feature counts any.
     */
    class Activation(val cost: Cost, val effect: Effect) {
        /** The part of the turn using it takes: the Bonus Action, as Second Wind's, or none, as Action Surge's. */
        enum class Cost { BonusAction, Free }

        /** What using it does to the one using it. */
        sealed interface Effect {
            /** It regains Hit Points, as Second Wind's 1d10 plus the Fighter level. */
            class Heal(val amount: Amount) : Effect

            /** It takes one more action this turn, as Action Surge gives, once a turn. */
            data object ExtraAction : Effect

            /**
             * Before it has moved this turn, it gives its next attack Advantage and can't move until the turn ends, as
             * Steady Aim does.
             */
            data object SteadyAim : Effect
        }
    }
}
