package com.yonatankarp.reroll.dnd.treasure

import kotlin.jvm.JvmInline

/** An amount of money, counted in copper pieces: never less than none. */
@JvmInline
value class Coins private constructor(val copper: Int) : Comparable<Coins> {
    operator fun plus(other: Coins): Coins {
        require(other.copper <= Int.MAX_VALUE - copper) { "Coins can't go past ${Int.MAX_VALUE} copper" }
        return Coins(copper + other.copper)
    }

    /** So much [count] times over, as gold paid to each member of a party. */
    operator fun times(count: Int): Coins {
        require(count >= 0) { "Coins are counted no times or more, not $count" }
        val total = copper.toLong() * count
        check(total <= Int.MAX_VALUE) { "Coins can't go past ${Int.MAX_VALUE} copper" }
        return Coins(total.toInt())
    }

    /** What is left after paying [other]: none when it is more than there is. */
    infix fun lessUpTo(other: Coins): Coins = Coins(maxOf(0, copper - other.copper))

    override fun compareTo(other: Coins): Int = copper.compareTo(other.copper)

    /** The coins as a purse is told: the gold, silver and copper pieces there are, as "12 gp, 5 sp", or "0 gp". */
    override fun toString(): String {
        val pieces = listOf(copper / GOLD to "gp", copper / SILVER % SILVER to "sp", copper % SILVER to "cp")
            .filter { (count, _) -> count > 0 }
        return if (pieces.isEmpty()) "0 gp" else pieces.joinToString(", ") { (count, coin) -> "$count $coin" }
    }

    companion object {
        val None: Coins = Coins(0)

        fun parse(copper: Int): Coins? = if (copper >= 0) Coins(copper) else null

        fun of(copper: Int): Coins = requireNotNull(parse(copper)) { "Coins can't be $copper copper" }

        private const val GOLD = 100
        private const val SILVER = 10
    }
}
