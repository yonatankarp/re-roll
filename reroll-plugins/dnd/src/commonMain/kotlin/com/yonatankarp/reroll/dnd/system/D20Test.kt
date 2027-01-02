package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.dice.d20Again
import com.yonatankarp.reroll.dnd.dice.d20Rolled
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * A D20 Test made: the d20 that counted, and the total; the higher of its two d20s under Advantage or Disadvantage
 * ([kept], null for one die), what the effects on the roller [added] with their dice, and the d20 rolled beside the one
 * that counted and [setAside], null for one die.
 */
internal data class D20Test(
    val natural: D20Face,
    val total: Int,
    val kept: D20Face? = null,
    val added: Int = 0,
    val setAside: D20Face? = null,
) {
    /** What a D20 Test rolled again keeps from its first roll: the higher d20 ([kept], null for one die), and what was [added]. */
    data class Again(val kept: D20Face?, val added: Int)
}

/**
 * [this] creature's D20 Test, the one order every attack roll, saving throw, ability check and Initiative roll is made
 * in: the d20 with [edge] first, then its [bonus], which already takes off what its Exhaustion and an ordeal do
 * ([Actor.d20Penalty]), then what the effects on it add to rolls of the kind [adds], a check's only with its [skill],
 * their dice rolled after the d20.
 * A roll of no such kind rolls nothing after the d20. A halfling's Luck rolls the first d20 showing a 1 again, right
 * after the d20s and before any such dice.
 *
 * A test rolled [again] rerolls one die only: the lower d20 beside the one it [D20Test.Again.kept] ([d20Again]), its
 * effects' dice not rolled again but [D20Test.Again.added] as they were.
 */
internal fun Actor.rollD20Test(
    edge: Edge,
    bonus: Int,
    adds: RollBonus.Roll?,
    dice: Dice,
    again: D20Test.Again? = null,
    skill: Skill? = null,
): D20Test {
    // shortcut: a 1 on the one die rolled again stands, a halfling's too, since a test kept between its two rolls does
    // not say whether Luck already rolled one of its dice (weaker than printed); upgrade when it does.
    val lucky = Passive.RerollsAOne in build?.passives.orEmpty()
    val die = if (again == null) dice.d20Rolled(edge, rerollsAOne = lucky) else dice.d20Again(edge, again.kept)
    val rolled = again?.added ?: adds?.let { rolledBonus(it, dice, skill) } ?: 0
    return D20Test(die.counts, die.counts.value + bonus + rolled, die.higher, rolled, die.setAside)
}
