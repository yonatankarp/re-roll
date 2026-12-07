package com.yonatankarp.reroll.yaml.plugin

/** What a rule system makes of a value of a plugin's file: its own class of one, or each thing wrong with it. */
sealed interface Decoded<out T> {
    /**
     * The [value] the system plays, and each piece of what was written that it reads and does not play yet, in the
     * order the system found them, each at its place in the value. Those pieces are told, and refuse nothing; a part
     * of a story the system cannot play at all is [Refused], never read as something else in its place.
     */
    class Read<out T>(val value: T, notPlayed: List<NotPlayedYet> = emptyList()) : Decoded<T> {
        val notPlayed: List<NotPlayedYet> = notPlayed.toList()
    }

    /** Each thing wrong with the value, at its place in the value, in the order the system checks them. */
    class Refused(flaws: List<Flaw>) : Decoded<Nothing> {
        val flaws: List<Flaw> = flaws.toList()

        init {
            require(this.flaws.isNotEmpty()) { "A value is refused for something" }
        }
    }
}
