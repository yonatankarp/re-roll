package com.yonatankarp.reroll.dnd.difficulty

/** How hard the player asked the game to be. It changes only the damage the party takes. */
enum class Difficulty {
    Story,
    Normal,
    Hard,
    ;

    /**
     * What [amount] damage to a party member comes to: a third on Story, half again on Hard, rounded to the nearest
     * with a half going up, and never less than 1. No damage, or less, is left as it is.
     */
    fun partyShare(amount: Int): Int {
        if (amount <= 0) return amount
        // Whole-number forms of round(amount / 3) and round(amount * 1.5).
        val share = when (this) {
            Story -> (amount + 1) / 3
            Normal -> amount
            Hard -> (3 * amount + 1) / 2
        }
        return maxOf(1, share)
    }
}
