package com.yonatankarp.reroll.ui.frame

/** The player's text size, a share of the book's own; the system's text size scales it too. */
enum class TextSize(val percent: Int) {
    Regular(100),
    Large(115),
    Larger(130),
    Huge(150),
    Largest(175),
    ;

    /** The step below, or none at the smallest. */
    val smaller: TextSize? get() = entries.getOrNull(ordinal - 1)

    /** The step above, or none at the largest. */
    val larger: TextSize? get() = entries.getOrNull(ordinal + 1)
}
