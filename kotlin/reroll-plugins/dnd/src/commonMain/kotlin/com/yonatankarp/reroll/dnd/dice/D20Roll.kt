package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.kernel.dice.Dice

/** Rolls a d20 and gives the face that counts: one die, or two with Advantage (the higher) or Disadvantage (the lower). */
fun Dice.d20(edge: Edge): D20Face {
    val first = D20Face.of(roll(Die.D20.sides))
    return when (edge) {
        Edge.None -> first
        Edge.Advantage -> maxOf(first, D20Face.of(roll(Die.D20.sides)))
        Edge.Disadvantage -> minOf(first, D20Face.of(roll(Die.D20.sides)))
    }
}
