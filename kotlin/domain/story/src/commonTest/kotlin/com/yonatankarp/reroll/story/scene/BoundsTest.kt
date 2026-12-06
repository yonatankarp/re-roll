package com.yonatankarp.reroll.story.scene

import kotlin.test.Test
import kotlin.test.assertEquals

class BoundsTest {
    // inBounds in engine/story/runtime.ts, asked of a clock at each value from -3 to 6 ("bounds" rows of
    // oracle-story5.ts). A most below the least is accepted there too, and lets nothing through.
    @Test
    fun `both ends are let through`() {
        // Given
        val rows = mapOf(
            "at least 2" to (Bounds.AtLeast(2) to listOf(2, 3, 4, 5, 6)),
            "at most 2" to (Bounds.AtMost(2) to listOf(-3, -2, -1, 0, 1, 2)),
            "1 to 3" to (Bounds.Between(1, 3) to listOf(1, 2, 3)),
            "5 to 3" to (Bounds.Between(5, 3) to emptyList()),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.mapValues { (_, row) -> (-3..6).filter(row.first::allows) }

        // Then
        assertEquals(expected, actual)
    }
}
