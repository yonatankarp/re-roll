package com.yonatankarp.reroll.application.port.input.update

/** What came of looking for an update. None of it stops the game: a check that fails offers nothing. */
sealed interface Checked {
    /** No newer release has an installer for this machine. */
    data object UpToDate : Checked

    /** A newer release has [the installer][Update] for this machine, to offer the player. */
    data class Ready(val update: Update) : Checked

    /** Where the releases live could not be read, for what [said] says. */
    data class Failed(val said: String) : Checked
}
