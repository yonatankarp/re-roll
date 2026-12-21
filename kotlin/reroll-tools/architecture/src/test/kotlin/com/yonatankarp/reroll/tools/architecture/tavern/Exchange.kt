package com.yonatankarp.reroll.tools.architecture.tavern

/** A generic interface with an `in` and an `out` parameter, each bounded. */
interface Exchange<in Paid : Comparable<Paid>, out Change : Coin> {
    fun trade(paid: Paid): List<Change>
}
