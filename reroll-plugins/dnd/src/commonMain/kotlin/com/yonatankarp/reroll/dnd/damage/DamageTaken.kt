package com.yonatankarp.reroll.dnd.damage

/** What damage comes to once a creature's defences have had their say. */
sealed interface DamageTaken {
    /** It loses this many Hit Points: none when it shrugged the damage off. */
    data class Hurt(val amount: Int) : DamageTaken {
        init {
            require(amount >= 0) { "A creature can't be hurt by $amount" }
        }
    }

    /** It absorbed the damage and regains this many Hit Points instead. */
    data class Healed(val amount: Int) : DamageTaken {
        init {
            require(amount >= 0) { "A creature can't be healed by $amount" }
        }
    }
}
