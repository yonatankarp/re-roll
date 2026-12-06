package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.kernel.dice.Dice

/** Dice that show the faces a test lists, in order, and fail when asked for one more. */
class ScriptedDice(faces: List<Int>) : Dice {
    private val coming = ArrayDeque(faces)

    /** The faces not rolled yet. */
    val left: List<Int> get() = coming.toList()

    override fun below(count: Int): Int {
        val face = coming.removeFirst()
        require(face in 1..count) { "A d$count can't show $face" }
        return face - 1
    }
}
