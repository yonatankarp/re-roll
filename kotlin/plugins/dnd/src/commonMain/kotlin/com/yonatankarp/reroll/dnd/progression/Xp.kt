package com.yonatankarp.reroll.dnd.progression

import kotlin.jvm.JvmInline

/** Experience Points a character has earned: never fewer than none. */
@JvmInline
value class Xp private constructor(private val value: Int) {
    /** The level these points have reached. */
    val level: Level get() = Level.of(NEEDED.count { value >= it })

    /** These points and [points] more. */
    operator fun plus(points: Int): Xp = of(value + points)

    /** The points still needed to reach [level]: none or fewer when it is reached already. */
    fun toReach(level: Level): Int = NEEDED[level.value - 1] - value

    companion object {
        fun parse(value: Int): Xp? = if (value >= 0) Xp(value) else null

        fun of(value: Int): Xp = requireNotNull(parse(value)) { "Experience Points can't be $value" }
    }
}

// The points each level needs, from level 1 upward.
private val NEEDED = listOf(
    0, 300, 900, 2_700, 6_500, 14_000, 23_000, 34_000, 48_000, 64_000, 85_000, 100_000,
    120_000, 140_000, 165_000, 195_000, 225_000, 265_000, 305_000, 355_000,
)
