package com.yonatankarp.reroll.dnd.ability

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScoreMethodTest {
    @Test
    fun `a score costs one point a step from 8 to 13, and two a step from 13 to 15`() {
        // Given
        val table = listOf(8 to 0, 9 to 1, 10 to 2, 11 to 3, 12 to 4, 13 to 5, 14 to 7, 15 to 9)
        val expected = table.map { (_, cost) -> cost }

        // When
        val actual = table.map { (score, _) -> ScoreMethod.pointsSpent(abilityScores(score, 8, 8, 8, 8, 8)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the points spent are the costs of all six scores together`() {
        // Given
        val expected = 27

        // When
        val actual = ScoreMethod.pointsSpent(abilityScores(13, 13, 13, 12, 12, 12))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a score of 7 first, 16 in the middle or 7 last can't be bought`() {
        // Given
        val unbuyable = listOf(
            abilityScores(7, 10, 10, 10, 10, 15),
            abilityScores(8, 8, 16, 8, 8, 8),
            abilityScores(15, 15, 8, 8, 10, 7),
        )
        val expected = listOf<Int?>(null, null, null)

        // When
        val actual = unbuyable.map(ScoreMethod::pointsSpent)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scores bought with exactly the budget of 27 points are allowed`() {
        // Given
        val scores = abilityScores(15, 15, 15, 8, 8, 8)

        // When
        val actual = ScoreMethod.PointBuy.allows(scores)

        // Then
        assertTrue(actual)
    }

    @Test
    fun `scores that cost 28 points are over the budget`() {
        // Given
        val scores = abilityScores(15, 15, 15, 9, 8, 8)

        // When
        val actual = ScoreMethod.PointBuy.allows(scores)

        // Then
        assertFalse(actual)
    }

    @Test
    fun `scores all of 8 cost nothing and are allowed`() {
        // Given
        val scores = abilityScores(8, 8, 8, 8, 8, 8)

        // When
        val actual = ScoreMethod.PointBuy.allows(scores)

        // Then
        assertTrue(actual)
    }

    @Test
    fun `a score that can't be bought is never allowed with points`() {
        // Given
        val scores = abilityScores(16, 8, 8, 8, 8, 8)

        // When
        val actual = ScoreMethod.PointBuy.allows(scores)

        // Then
        assertFalse(actual)
    }

    @Test
    fun `the standard array is allowed placed in any order`() {
        // Given
        val placed = listOf(abilityScores(15, 14, 13, 12, 10, 8), abilityScores(8, 10, 12, 13, 14, 15))
        val expected = listOf(true, true)

        // When
        val actual = placed.map(ScoreMethod.Standard::allows)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the standard array allows only its own six values`() {
        // Given
        val others = listOf(
            abilityScores(15, 15, 13, 12, 10, 8),
            abilityScores(15, 14, 13, 12, 10, 10),
            abilityScores(13, 13, 13, 12, 12, 12),
        )
        val expected = listOf(false, false, false)

        // When
        val actual = others.map(ScoreMethod.Standard::allows)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the standard array bought with points costs the whole budget`() {
        // Given
        val expected = ScoreMethod.POINT_BUY_BUDGET

        // When
        val actual = ScoreMethod.pointsSpent(abilityScores(15, 14, 13, 12, 10, 8))

        // Then
        assertEquals(expected, actual)
    }
}
