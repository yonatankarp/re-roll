package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.kernel.dice.Dice

/** A d20 as it was rolled: every die in the order it fell, and the one that counts. */
class D20Roll internal constructor(val natural: D20Face, val rolls: List<D20Face>)

/**
 * Rolls a d20: one die, or two with Advantage (the higher counts) or Disadvantage (the lower).
 * With [rerollOnes] a die that comes up 1 is rolled again at once and the new roll stands, even another 1.
 * With [thirdDie] Advantage rolls three.
 */
fun Dice.d20(edge: Edge, rerollOnes: Boolean, thirdDie: Boolean): D20Roll {
    val count = when (edge) {
        Edge.None -> 1
        Edge.Advantage -> if (thirdDie) 3 else 2
        Edge.Disadvantage -> 2
    }
    val rolls = List(count) {
        val face = D20Face.of(roll(Die.D20.sides))
        if (face == D20Face.ONE && rerollOnes) D20Face.of(roll(Die.D20.sides)) else face
    }
    val natural = when (edge) {
        Edge.None, Edge.Advantage -> rolls.max()
        Edge.Disadvantage -> rolls.min()
    }
    return D20Roll(natural, rolls)
}
