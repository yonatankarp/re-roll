package com.yonatankarp.reroll.ui.frame

/**
 * Something that went wrong, told to the player in plain [words], with the [details] of what went wrong, a line each,
 * for whoever can fix it, possibly none. The details are kept as they are now whatever becomes of the list.
 */
@ConsistentCopyVisibility
data class Notice private constructor(val words: String, val details: List<String>) {
    companion object {
        /** A notice of [words], and of [details], if any. */
        operator fun invoke(words: String, details: List<String> = emptyList()): Notice = Notice(words, details.toList())
    }
}

/** The words for an adventure that cannot be opened. */
internal const val CANT_OPEN = "This adventure couldn't be opened."

/** The words for a save that cannot be taken up again. */
internal const val CANT_LOAD = "This save couldn't be opened. It may be damaged, or from an older version of the adventure."

/** The heading of a menu that cannot be read. */
internal const val MENU_UNREAD = "The menu couldn't be opened"

/** The words for a menu whose adventures or saves cannot be read. */
internal const val CANT_READ_MENU = "The game couldn't read its adventures or saves. Try again, or restart the game."

/** The words for anything else the game could not do. */
internal const val SOMETHING_WRONG = "That didn't work. Try again; Details says what went wrong."

/** What a screen waiting on the game says while the game reads what it shows. */
internal const val ONE_MOMENT = "One moment…"

/** What the setup says while its adventure is opened. */
internal const val OPENING = "Opening the book…"
