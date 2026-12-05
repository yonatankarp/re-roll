package com.yonatankarp.reroll.kernel.dice

/** Dice that remember what they rolled and where they stopped, so a run can log both and carry on later. */
class SeededDice(start: RngState) : Dice {
    var state: RngState = start
        private set
    private val recorded = mutableListOf<Dice.Roll>()
    val rolls: List<Dice.Roll> get() = recorded

    override fun below(count: Int): Int {
        require(count >= 1) { "Dice can't roll below $count" }
        // Rejecting the uneven tail avoids the bias a plain modulo would give.
        val limit = UINT32_RANGE - UINT32_RANGE % count
        while (true) {
            val (next, drawn) = state.next()
            state = next
            if (drawn.toLong() < limit) {
                val value = (drawn.toLong() % count).toInt()
                recorded += Dice.Roll(count, value)
                return value
            }
        }
    }
}

private const val UINT32_RANGE = 1L shl 32
