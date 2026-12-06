package com.yonatankarp.reroll.dnd.health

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
        fun of(natural: Int, total: Int): DeathSave = when {
            natural == 20 -> Revived
            natural == 1 -> Failures(2)
            total >= 10 -> Success
            else -> Failures(1)
        }
    }
}
