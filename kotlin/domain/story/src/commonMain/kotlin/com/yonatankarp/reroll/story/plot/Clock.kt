package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.SystemEffect

class Clock<out E : SystemEffect>(val id: ClockId, val max: Int, thresholds: List<ClockThreshold<E>>) {
    val thresholds: List<ClockThreshold<E>> = thresholds.toList()

    init {
        require(max >= 1) { "Clock $id needs a max of 1 or more, not $max" }
        for (threshold in this.thresholds) {
            require(threshold.value <= max) { "Clock $id: ${threshold.value} is above its max" }
        }
    }

    /** What the clock shows [by] steps on from [value]: it stops at its max. */
    fun advanced(value: Int, by: Int): Int = minOf(value + by, max)

    /** What moving on from [before] to [after] sets off: every threshold passed or reached, in the order written. */
    fun crossed(before: Int, after: Int): List<StoryEffect<E>> =
        thresholds.filter { before < it.value && it.value <= after }.flatMap { it.effects.all }
}
