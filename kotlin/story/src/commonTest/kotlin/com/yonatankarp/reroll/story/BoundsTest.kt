package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals

class BoundsTest {
    // inBounds in engine/story/runtime.ts, asked of a clock at each value from -3 to 6 ("bounds" rows of
    // oracle-story5.ts). A most below the least is accepted there too, and lets nothing through.
    @Test
    fun bothEndsAreLetThrough() {
        val allowed = mapOf(
            "at least 2" to (Bounds.AtLeast(2) to listOf(2, 3, 4, 5, 6)),
            "at most 2" to (Bounds.AtMost(2) to listOf(-3, -2, -1, 0, 1, 2)),
            "1 to 3" to (Bounds.Between(1, 3) to listOf(1, 2, 3)),
            "2 to 2" to (Bounds.Between(2, 2) to listOf(2)),
            "5 to 3" to (Bounds.Between(5, 3) to emptyList()),
            "at least -1" to (Bounds.AtLeast(-1) to listOf(-1, 0, 1, 2, 3, 4, 5, 6)),
            "at most -1" to (Bounds.AtMost(-1) to listOf(-3, -2, -1)),
            "-2 to 0" to (Bounds.Between(-2, 0) to listOf(-2, -1, 0)),
        )
        assertEquals(
            allowed.mapValues { (_, row) -> row.second },
            allowed.mapValues { (_, row) -> (-3..6).filter(row.first::allows) },
        )
    }
}
