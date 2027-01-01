package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// The odds a chance falls in, at the edges a d20 lands on: 7, 8, 12 and 13 faces in twenty that go the roller's way.

class OddsBandTest {
    @Test
    fun `each chance a d20 gives falls in its odds, three in five even and two in five even`() {
        // Given
        val table = listOf(
            7.0 / 20 to Odds.LongShot,
            8.0 / 20 to Odds.EvenOdds,
            12.0 / 20 to Odds.EvenOdds,
            13.0 / 20 to Odds.Likely,
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { Odds.of(it.first) }

        // Then
        assertEquals(expected, actual)
    }
}
