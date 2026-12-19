package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A number worked out from a creature: its `base`, 0 when not written, the terms it adds, and the least it comes to.
 * A term the rules do not play yet is left out of the sum and told.
 */
internal val FORMULA: Reads<Formula> = Keys.map {
    val base = optional("base", Values.whole()) ?: 0
    val terms = optional("add", Values.list(TERM)).orEmpty()
    val min = optional("min", Values.whole())
    Formula(base, terms, min)
}

/**
 * How much an effect gives: `dice`, as many as a scaling number says where `diceCount` names one, a `bonus`, or both.
 * The other ways dice are rolled (a die size from a scaling number, rerolls, the highest faces, dice that explode or
 * count twice, half of them) are not played yet.
 */
internal val AMOUNT: Reads<Amount> = Keys.map {
    val dice = optional("dice", DICE)
    val countFrom = optional("diceCount", SCALING_KEY)
    val bonus = optional("bonus", FORMULA)
    notPlayed(*KnownKeys.rolled.without("dice", "diceCount"))
    val rolled = dice?.let { Amount.Rolled(it, countFrom) }
    when {
        countFrom != null && !has("dice") -> refuse("diceCount", Problem.InvalidInput)
        !has("dice") && !has("bonus") -> refuseWhole(Problem.InvalidInput)
        rolled == null && bonus == null -> null
        else -> Amount(rolled, bonus)
    }
}

/** An amount that adds a `bonus` and rolls no dice; each way of rolling dice written is told. */
internal val FLAT_AMOUNT: Reads<Formula> = Keys.map {
    val bonus = required("bonus", FORMULA)
    notPlayed(*KnownKeys.rolled)
    bonus?.takeIf { allPlayed }
}

/** A scaling number's key, as sneakAttackD6. */
internal val SCALING_KEY: Reads<ScalingKey> = { value, at, found ->
    Values.text(value, at, found)?.let { ScalingKey.parse(it) ?: null.also { found.flaws += Flaw(at, Problem.InvalidInput) } }
}
