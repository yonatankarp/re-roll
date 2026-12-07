package com.yonatankarp.reroll.run.start

import com.yonatankarp.reroll.kernel.dice.RngState

/** What a run is started from: the same seed opens the same world and plays the same dice. */
@JvmInline
value class Seed(private val text: String) {
    init {
        require(text.isNotEmpty()) { "A seed needs at least one character" }
    }

    override fun toString(): String = text

    companion object {
        /** The seed [text] names, or none when it is empty. */
        fun parse(text: String): Seed? = if (text.isNotEmpty()) Seed(text) else null
    }
}

/** Where the play dice of a run started from this seed stand before anything is rolled. */
internal val Seed.playDice: RngState get() = RngState.fromSeed("$this:play")
