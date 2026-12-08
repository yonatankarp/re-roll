package com.yonatankarp.reroll.application.port.input.update

/** What came of installing an update. */
sealed interface Installed {
    /** The installer was checked and is running; the game closes so it can be replaced. */
    data object HandedOver : Installed

    /** The installer downloaded is not the one the release signed, so it was not run. */
    data object Tampered : Installed

    /** The installer could not be downloaded or started, for what [said] says, so nothing was installed. */
    data class Failed(val said: String) : Installed
}
