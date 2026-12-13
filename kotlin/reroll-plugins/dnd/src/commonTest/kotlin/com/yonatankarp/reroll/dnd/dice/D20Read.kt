package com.yonatankarp.reroll.dnd.dice

/** A d20 as a test reads it: the face that counts, and the faces its dice did not roll. */
data class D20Read(val natural: Int, val facesLeft: List<Int>)

fun D20Face.readFrom(dice: ScriptedDice) = D20Read(value, dice.left)
