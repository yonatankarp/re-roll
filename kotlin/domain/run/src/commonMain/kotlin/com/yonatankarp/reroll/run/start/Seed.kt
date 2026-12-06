package com.yonatankarp.reroll.run.start

import kotlin.jvm.JvmInline

/** What a run is started from: the same seed opens the same world and plays the same dice. */
@JvmInline
value class Seed(private val text: String) {
    init {
        require(text.isNotEmpty()) { "A seed needs at least one character" }
    }

    override fun toString(): String = text
}
