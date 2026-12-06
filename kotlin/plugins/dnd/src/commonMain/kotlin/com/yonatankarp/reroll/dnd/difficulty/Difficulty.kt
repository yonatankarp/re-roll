package com.yonatankarp.reroll.dnd.difficulty

/** How hard the player asked the game to be. It changes only the damage the party takes. */
enum class Difficulty(val share: PartyShare) {
    Story(PartyShare.of(1.0 / 3)),
    Normal(PartyShare.of(1.0)),
    Hard(PartyShare.of(1.5)),
    ;

    /**
     * What [amount] damage to a party member comes to: a third on Story, half again on Hard, rounded to the nearest
     * with a half going up, and never less than 1. No damage, or less, is left as it is.
     */
    fun partyShare(amount: Int): Int = share.of(amount)
}
