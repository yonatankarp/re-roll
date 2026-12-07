package com.yonatankarp.reroll.blackbox

/** What came of a command. */
sealed interface Played {
    /** The run shows [screen], and the command was [refused] for that reason, or taken when none. */
    data class Shown(val screen: Screen, val refused: Refusal?) : Played

    /** The game could not do what the command asks, for [said], and the contract has no refusal for it. */
    data class Stopped(val said: String) : Played

    /** The game has no use case for [command] yet: the session layer's, which lists and deletes saves. */
    data class Owed(val command: Command) : Played
}
