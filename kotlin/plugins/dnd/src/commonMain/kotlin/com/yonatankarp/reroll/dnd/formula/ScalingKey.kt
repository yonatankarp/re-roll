package com.yonatankarp.reroll.dnd.formula

import kotlin.jvm.JvmInline

/**
 * The name of a number in a class's level table that grows with its level, such as secondWind or divineSpark. An
 * ability modifier written as a key ("mod:wis", for Sear Undead's dice) is not a key yet.
 */
@JvmInline
value class ScalingKey private constructor(private val name: String) {
    override fun toString(): String = name

    companion object {
        private val PATTERN = Regex("[a-z][A-Za-z0-9]*")

        fun parse(text: String): ScalingKey? = if (PATTERN.matches(text)) ScalingKey(text) else null

        fun of(text: String): ScalingKey = requireNotNull(parse(text)) { "Not a scaling key: \"$text\"" }
    }
}
