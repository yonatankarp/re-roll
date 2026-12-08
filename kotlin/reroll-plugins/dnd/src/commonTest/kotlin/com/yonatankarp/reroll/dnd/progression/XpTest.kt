package com.yonatankarp.reroll.dnd.progression

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class XpTest {
    @Test
    fun `points reach a level exactly at its threshold and not one below`() {
        // Given
        val table = listOf(
            0 to 1, 1 to 1, 299 to 1, 300 to 2, 301 to 2, 899 to 2, 900 to 3, 2_699 to 3, 2_700 to 4, 6_499 to 4,
            6_500 to 5, 13_999 to 5, 14_000 to 6, 22_999 to 6, 23_000 to 7, 33_999 to 7, 34_000 to 8, 47_999 to 8,
            48_000 to 9, 63_999 to 9, 64_000 to 10, 84_999 to 10, 85_000 to 11, 99_999 to 11, 100_000 to 12,
            119_999 to 12, 120_000 to 13, 139_999 to 13, 140_000 to 14, 164_999 to 14, 165_000 to 15, 194_999 to 15,
            195_000 to 16, 224_999 to 16, 225_000 to 17, 264_999 to 17, 265_000 to 18, 304_999 to 18, 305_000 to 19,
            354_999 to 19, 355_000 to 20, 355_001 to 20, 1_000_000 to 20, Int.MAX_VALUE to 20,
        )
        val expected = table.map { (_, level) -> Level.of(level) }

        // When
        val actual = table.map { (xp, _) -> Xp.parse(xp)?.level }

        // Then
        assertEquals<List<Level?>>(expected, actual)
    }

    @Test
    fun `fewer than no points are not read`() {
        // Given
        val refused = listOf(-1, Int.MIN_VALUE)
        val expected = refused.map<Int, Xp?> { null }

        // When
        val actual = refused.map(Xp::parse)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking outright for points that cannot be fails`() {
        // Given
        val expected = "Experience Points can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Xp.of(-1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `points still needed for a level are what its threshold asks beyond those earned`() {
        // Given
        val table = listOf(
            // points earned, level, points still needed
            Triple(0, 2, 300),
            Triple(100, 2, 200),
            Triple(299, 2, 1),
            Triple(300, 2, 0),
            Triple(450, 2, -150),
            Triple(305_000, 20, 50_000),
        )
        val expected = table.map { (_, _, needed) -> needed }

        // When
        val actual = table.map { (xp, level, _) -> Xp.of(xp).toReach(Level.of(level)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `points added to points earned reach the level of their sum`() {
        // Given
        val expected = Level.of(3)

        // When
        val actual = (Xp.of(300) + 600).level

        // Then
        assertEquals(expected, actual)
    }
}
