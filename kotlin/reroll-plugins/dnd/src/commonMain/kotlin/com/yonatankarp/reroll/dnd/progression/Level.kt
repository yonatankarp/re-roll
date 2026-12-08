package com.yonatankarp.reroll.dnd.progression

import kotlin.jvm.JvmInline

/** A character's level: 1 to 20. */
@JvmInline
value class Level private constructor(val value: Int) {
    /** 2 at level 1, and one more at levels 5, 9, 13 and 17. */
    val proficiencyBonus: Int get() = 2 + (value - 1) / 4

    /** The level after this one: none after 20. */
    val next: Level? get() = parse(value + 1)

    companion object {
        fun parse(value: Int): Level? = if (value in 1..20) Level(value) else null

        fun of(value: Int): Level = requireNotNull(parse(value)) { "A level is 1 to 20, not $value" }
    }
}
