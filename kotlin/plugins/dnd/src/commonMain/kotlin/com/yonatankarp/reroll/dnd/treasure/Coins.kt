package com.yonatankarp.reroll.dnd.treasure

import kotlin.jvm.JvmInline

/** An amount of money, counted in copper pieces: never less than none. */
@JvmInline
value class Coins private constructor(val copper: Int) {
    operator fun plus(other: Coins): Coins {
        check(other.copper <= Int.MAX_VALUE - copper) { "Coins can't go past ${Int.MAX_VALUE} copper" }
        return Coins(copper + other.copper)
    }

    /** What is left after paying [other]: none when it is more than there is. */
    infix fun lessUpTo(other: Coins): Coins = Coins(maxOf(0, copper - other.copper))

    companion object {
        val None: Coins = Coins(0)

        fun parse(copper: Int): Coins? = if (copper >= 0) Coins(copper) else null

        fun of(copper: Int): Coins = requireNotNull(parse(copper)) { "Coins can't be $copper copper" }
    }
}
