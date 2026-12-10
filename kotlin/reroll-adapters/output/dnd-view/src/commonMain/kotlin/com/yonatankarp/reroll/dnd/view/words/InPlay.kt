package com.yonatankarp.reroll.dnd.view.words

/** How much of a feature or feat the rules play, in the words a sheet and the making of a hero show. */
enum class InPlay(val words: String) {
    /** All of it. */
    Full("In play"),

    /** Some of it. */
    Partly("Partly in play"),

    /** None of it: its text is all there is. */
    TextOnly("Text only"),
}
