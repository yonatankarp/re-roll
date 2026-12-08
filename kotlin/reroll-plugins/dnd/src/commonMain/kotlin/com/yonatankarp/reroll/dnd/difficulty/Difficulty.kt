package com.yonatankarp.reroll.dnd.difficulty

/**
 * How hard the player asked the game to be. It changes only the damage the party takes: its [share], or less in a fight
 * that starts under more pressure than [mostPressure], the most a fight may start with at this difficulty.
 */
enum class Difficulty(val share: PartyShare, val mostPressure: Double) {
    Story(PartyShare.of(1.0 / 3), 0.2),
    Normal(PartyShare.of(1.0), 0.8),
    Hard(PartyShare.of(1.5), 1.0),
}
