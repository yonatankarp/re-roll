package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.system.SystemEffect
import kotlin.jvm.JvmInline

class Clock<out E : SystemEffect>(val id: Id, val max: Int, thresholds: List<Threshold<E>>, val label: String) {
    val thresholds: List<Threshold<E>> = thresholds.toList()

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

    /** The slug of a clock, which can't be mistaken for the slug of anything else. */
    @JvmInline
    value class Id(private val slug: Slug) {
        override fun toString(): String = slug.toString()
    }

    /** What a clock sets off when it reaches [value]. */
    class Threshold<out E : SystemEffect>(val value: Int, val effects: Effects<E>) {
        init {
            require(value >= 1) { "A clock starts at 0, so it can't reach $value" }
        }
    }
}
