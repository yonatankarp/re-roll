package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.dice.d20
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.dice.Dice

/** A D20 Test made: the d20 that counted, and the total. */
internal data class D20Test(val natural: D20Face, val total: Int)

/**
 * [this] creature's D20 Test, the one order every attack roll, saving throw, ability check and Initiative roll is made
 * in: the d20 with [edge] first, then its [bonus], which already takes off what its Exhaustion does
 * ([Actor.Exhaustion.d20Penalty]), then what the effects on it add to rolls of the kind [adds], their dice rolled after
 * the d20. A roll of no such kind rolls nothing after the d20.
 */
internal fun Actor.rollD20Test(edge: Edge, bonus: Int, adds: RollBonus.Roll?, dice: Dice): D20Test {
    val natural = dice.d20(edge, rerollOnes = false, thirdDie = false).natural
    val rolled = adds?.let { rolledBonus(it, dice) } ?: 0
    return D20Test(natural, natural.value + bonus + rolled)
}
