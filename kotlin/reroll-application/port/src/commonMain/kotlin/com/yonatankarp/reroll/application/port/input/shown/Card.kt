package com.yonatankarp.reroll.application.port.input.shown

/**
 * A moment shown above the choices of the decision waited on, such as treasure just found: its [title], with an
 * [icon] beside it when it has one, its [lines], and a closing line, such as the purse after the find ([footer]). Its
 * lines are kept as they are now whatever becomes of the list given.
 */
@ConsistentCopyVisibility
data class Card private constructor(val title: String, val icon: Icon?, val lines: List<String>, val footer: String?) {
    /** A small picture drawn beside a card's title. */
    enum class Icon {
        /** A coin, for money found. */
        Coin,
    }

    companion object {
        operator fun invoke(title: String, icon: Icon?, lines: List<String>, footer: String?): Card =
            Card(title, icon, lines.toList(), footer)
    }
}
