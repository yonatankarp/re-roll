package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** Dice as `2d6`, of a die the rules roll. */
internal val DICE: Reads<DiceExpression> = { value, at, found ->
    Values.text(value, at, found)?.let { DiceExpression.parse(it) ?: null.also { found.flaws += Flaw(at, Problem.InvalidInput) } }
}
