package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.dice.d20Again
import com.yonatankarp.reroll.dnd.dice.d20Rolled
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
 * ([Actor.d20Penalty]), then what the effects on it add to rolls of the kind [adds], their dice rolled after the d20.
 * A roll of no such kind rolls nothing after the d20.
 *
 * A test rolled [again] rerolls one die only: the lower d20 beside the one it [D20Test.Again.kept] ([d20Again]), its
 * effects' dice not rolled again but [D20Test.Again.added] as they were.
 */
internal fun Actor.rollD20Test(edge: Edge, bonus: Int, adds: RollBonus.Roll?, dice: Dice, again: D20Test.Again? = null): D20Test {
    val die = if (again == null) dice.d20Rolled(edge) else dice.d20Again(edge, again.kept)
    val rolled = again?.added ?: adds?.let { rolledBonus(it, dice) } ?: 0
    return D20Test(die.counts, die.counts.value + bonus + rolled, die.higher, rolled, die.setAside)
}
