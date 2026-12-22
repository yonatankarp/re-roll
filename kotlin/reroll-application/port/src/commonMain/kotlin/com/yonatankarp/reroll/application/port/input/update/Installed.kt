package com.yonatankarp.reroll.application.port.input.update

/** What came of installing an update, which the player does from its release page. */
sealed interface Installed {
    /** The release page was opened in the system's browser. */
    data object HandedOver : Installed

    /** The release page could not be opened, for what [said] says. */
    data class Failed(val said: String) : Installed
}
