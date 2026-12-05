package com.yonatankarp.reroll.story

/** What a clock sets off when it reaches [value]. */
class ClockThreshold(val value: Int, val effects: Effects) {
    init {
        require(value >= 1) { "A clock starts at 0, so it can't reach $value" }
    }
}
