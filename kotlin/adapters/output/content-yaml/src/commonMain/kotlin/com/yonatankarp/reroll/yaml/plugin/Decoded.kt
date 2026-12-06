package com.yonatankarp.reroll.yaml.plugin

/** What a rule system makes of a value of a plugin's file: its own class of one, or each thing wrong with it. */
sealed interface Decoded<out T> {
    class Read<out T>(val value: T) : Decoded<T>

    /** Each thing wrong with the value, at its place in the value, in the order the system checks them. */
    class Refused(flaws: List<Flaw>) : Decoded<Nothing> {
        val flaws: List<Flaw> = flaws.toList()

        init {
            require(this.flaws.isNotEmpty()) { "A value is refused for something" }
        }
    }
}
