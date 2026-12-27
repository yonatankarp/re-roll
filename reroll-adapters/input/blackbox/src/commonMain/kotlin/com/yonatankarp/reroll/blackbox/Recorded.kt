package com.yonatankarp.reroll.blackbox

/** What came of recording a case. */
sealed interface Recorded {
    /** The case file's [text], showing [screens] screens, its start's among them. */
    data class Case(val text: String, val screens: Int) : Recorded

    /** The case could not be recorded, for [said]: a screen it stopped at, or a bot's answer not on screen. */
    data class Failed(val said: String) : Recorded
}
