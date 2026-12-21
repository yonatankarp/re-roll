package com.yonatankarp.reroll.dnd.rest

/** A rest the party takes, and the [hours] it lasts. */
enum class Rest(val hours: Int) {
    /** An hour's rest: Hit Dice spent to heal. */
    Short(1),

    /** A night's rest: Hit Points, Hit Dice and spell slots back. */
    Long(8),
}

/** The hours in a day: a party takes one Long Rest a day. */
private const val DAY_HOURS = 24

/**
 * What a Long Rest is called where it is offered: its eight hours, after the hours the party first waits when its last
 * Long Rest ended [sinceLongRest] hours ago, less than a day; none to wait before the party's first.
 */
fun longRestLabel(sinceLongRest: Int?): String {
    val wait = longRestWait(sinceLongRest)
    val hours = Rest.Long.hours
    return if (wait > 0) "Long rest (wait $wait hour${if (wait == 1) "" else "s"}, then $hours)" else "Long rest ($hours hours)"
}

/** The hours the party waits before a Long Rest when its last ended [sinceLongRest] hours ago: none after a day, or before its first. */
fun longRestWait(sinceLongRest: Int?): Int = maxOf(0, DAY_HOURS - (sinceLongRest ?: DAY_HOURS))
