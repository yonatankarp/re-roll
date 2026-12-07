package com.yonatankarp.reroll.dnd.dice

/** A d20 as a test reads it: the die that counts, every die as it stands, and the faces its dice did not roll. */
data class D20Read(val natural: Int, val rolls: List<Int>, val facesLeft: List<Int>)

fun D20Roll.readFrom(dice: ScriptedDice) = D20Read(natural.value, rolls.map { it.value }, dice.left)
