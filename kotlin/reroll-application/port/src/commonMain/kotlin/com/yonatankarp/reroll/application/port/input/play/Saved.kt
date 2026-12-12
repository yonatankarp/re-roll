package com.yonatankarp.reroll.application.port.input.play

/** What came of saving a run under a name. */
sealed interface Saved {
    /** The run is kept under the name, in place of whatever was kept there. */
    data object Kept : Saved

    /** The name is longer than the saves can keep a name, and nothing was kept. */
    data object NameTooLong : Saved

    /** The saves could not keep the run, for what [said] says, and whatever was kept under the name is as it was. */
    data class NotKept(val said: String) : Saved
}
