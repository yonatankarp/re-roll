package com.yonatankarp.reroll.blackbox

/** What came of a command. */
sealed interface Played {
    /**
     * The run shows [screen], and the command was [refused] for that reason, or taken when none; a listing of the
     * saves shows what is kept ([saves]), in the order their entries are written in, and any other command none.
     */
    data class Shown(val screen: Screen, val refused: Refusal?, val saves: List<KeptSave>? = null) : Played

    /** The game could not do what the command asks, for [said], and the contract has no refusal for it. */
    data class Stopped(val said: String) : Played
}
