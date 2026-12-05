package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.SystemEffect

/** What a clock sets off when it reaches [value]. */
class ClockThreshold<out E : SystemEffect>(val value: Int, val effects: Effects<E>) {
    init {
        require(value >= 1) { "A clock starts at 0, so it can't reach $value" }
    }
}
