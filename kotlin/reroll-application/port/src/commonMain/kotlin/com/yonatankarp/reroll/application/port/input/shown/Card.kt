package com.yonatankarp.reroll.application.port.input.shown

/**
 * A moment shown above the choices of the decision waited on, such as treasure just found or a rest taken: its
 * [title], with an [icon] beside it when it has one and a word on its far side ([aside]), such as how long a rest
 * took, its [lines], a row for each of the party it tells of ([members]), and a closing line, such as the purse after
 * the find ([footer]). A [fanfare] is a moment to celebrate, such as a level reached: drawn set apart, and heard as it
 * first comes. Its lines and rows are kept as they are now whatever becomes of the lists given.
 */
@ConsistentCopyVisibility
data class Card private constructor(
    val title: String,
    val icon: Icon?,
    val lines: List<String>,
    val footer: String?,
    val aside: String?,
    val members: List<Member>,
    val fanfare: Boolean,
) {
    /** A small picture drawn beside a card's title. */
    enum class Icon {
        /** A coin, for money found. */
        Coin,

        /** An hourglass, for a short rest. */
        ShortRest,

        /** A moon, for a long rest. */
        LongRest,
    }

    /**
     * One of the party as a card tells of them: by their [name], under a [heading] that names them too, with a [figure]
     * beside it, such as their hit points, the [gain] the moment brought to it, a [note] under it, and the [mark] of what
     * they are, such as their class, after it; and the [step] they stand at in a moment still under way, if it is one.
     */
    data class Member(
        val name: String,
        val heading: String,
        val figure: String?,
        val gain: Int?,
        val note: String?,
        val mark: com.yonatankarp.reroll.application.port.input.shown.Icon?,
        val step: Step? = null,
    ) {
        /** Where a member stands in a moment still under way: done, or the one the decision waited on is about. */
        enum class Step {
            /** Their part of the moment is over, such as a level taken. */
            Done,

            /** The decision waited on is theirs to make, such as a level's pick. */
            Choosing,
        }
    }

    companion object {
        operator fun invoke(title: String, icon: Icon?, lines: List<String>, footer: String?): Card =
            Card(title, icon, lines.toList(), footer, null, emptyList(), fanfare = false)

        /** A card telling of [members] of the party, with no lines of its own. */
        fun of(title: String, icon: Icon?, aside: String?, members: List<Member>, fanfare: Boolean = false): Card =
            Card(title, icon, emptyList(), null, aside, members.toList(), fanfare)
    }
}
