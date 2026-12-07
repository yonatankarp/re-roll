package com.yonatankarp.reroll.dnd.health

import com.yonatankarp.reroll.dnd.dice.D20Face

/** What a Death Saving Throw comes to. */
sealed interface DeathSave {
    /** Back up with 1 Hit Point. */
    data object Revived : DeathSave

    data object Success : DeathSave

    /** One failure, or two at once. */
    data class Failures(val count: Int) : DeathSave {
        init {
            require(count in 1..2) { "A Death Saving Throw fails once or twice, not $count times" }
        }
    }

    companion object {
        /**
         * [natural] is the roll the d20 counts as: a 20 revives and a 1 fails twice, whatever is added. Otherwise the
         * [total] succeeds at 10 or more.
         */
        fun of(natural: D20Face, total: Int): DeathSave = when {
            natural == D20Face.TWENTY -> Revived
            natural == D20Face.ONE -> Failures(2)
            total >= 10 -> Success
            else -> Failures(1)
        }
    }
}
