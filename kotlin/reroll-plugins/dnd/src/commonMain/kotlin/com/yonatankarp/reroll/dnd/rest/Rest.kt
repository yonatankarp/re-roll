package com.yonatankarp.reroll.dnd.rest

/** A rest the party takes, and the [hours] it lasts. */
enum class Rest(val hours: Int) {
    /** An hour's rest: Hit Dice spent to heal. */
    Short(1),

    /** A night's rest: Hit Points, Hit Dice and spell slots back. */
    Long(8),
}
