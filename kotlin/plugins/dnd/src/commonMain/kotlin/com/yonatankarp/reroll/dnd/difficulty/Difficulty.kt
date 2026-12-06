package com.yonatankarp.reroll.dnd.difficulty

/** How hard the player asked the game to be. It changes only the damage the party takes. */
enum class Difficulty(val share: PartyShare) {
    Story(PartyShare.of(1.0 / 3)),
    Normal(PartyShare.of(1.0)),
    Hard(PartyShare.of(1.5)),
}
