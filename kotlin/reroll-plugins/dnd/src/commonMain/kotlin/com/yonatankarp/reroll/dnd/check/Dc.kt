package com.yonatankarp.reroll.dnd.check

import kotlin.jvm.JvmInline

/** A Difficulty Class: the total a roll must reach to succeed, 1 or more. */
@JvmInline
value class Dc private constructor(val value: Int) {
    override fun toString(): String = "DC $value"

    companion object {
        fun parse(value: Int): Dc? = if (value >= 1) Dc(value) else null

        fun of(value: Int): Dc = requireNotNull(parse(value)) { "A DC is 1 or more, not $value" }
    }
}
