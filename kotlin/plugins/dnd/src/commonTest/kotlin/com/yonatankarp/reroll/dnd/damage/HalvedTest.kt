package com.yonatankarp.reroll.dnd.damage

import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d3.ts (halved).
class HalvedTest {
    @Test
    fun halfIsRoundedDownBelowZeroToo() {
        // Given
        val table = listOf(
            -5 to -3, -4 to -2, -3 to -2, -2 to -1, -1 to -1, 0 to 0, 1 to 0, 2 to 1, 3 to 1, 4 to 2, 5 to 2, 6 to 3, 7
            to 3, 8 to 4, 9 to 4,
        )
        val expected = table.map { (_, half) -> half }

        // When
        val actual = table.map { (amount, _) -> halved(amount) }

        // Then
        assertEquals(expected, actual)
    }
}
