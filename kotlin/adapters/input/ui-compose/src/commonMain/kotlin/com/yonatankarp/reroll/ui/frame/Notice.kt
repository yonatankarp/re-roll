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
