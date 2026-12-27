package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.coverOn
import kotlin.test.Test
import kotlin.test.assertEquals

// A map is drawn with @ on the attacker and # on a wall.
// The cover each square has from the attacker is drawn in its place: 0 none, 2 half, 5 three-quarters, T total.
class CoverWallsTest {
    @Test
    fun `a block of wall gives total cover in its shadow and less at the edges of it`() {
        // Given
        val map = listOf(
            "..........",
            "....##....",
            "....##....",
            "@.........",
        )
        val expected = listOf(
            "0000225TTT",
            "00002TTTTT",
            "0000022222",
            "0000000000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall from edge to edge gives total cover to everything behind it`() {
        // Given
        val map = listOf(
            "...#......",
            "...#......",
            "@..#......",
            "...#......",
        )
        val expected = listOf(
            "0002TTTTTT",
            "0002TTTTTT",
            "0000TTTTTT",
            "0002TTTTTT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a block of wall above the attacker hides the far corner of the field`() {
        // Given
        val map = listOf(
            "....",
            ".##.",
            ".##.",
            "@...",
        )
        val expected = listOf(
            "02TT",
            "02TT",
            "0022",
            "0000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall across the map hides everything above it`() {
        // Given
        val map = listOf(
            ".....",
            "#####",
            "..@..",
            ".....",
        )
        val expected = listOf(
            "TTTTT",
            "22022",
            "00000",
            "00000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the squares past the end of a wall have half cover or none`() {
        // Given
        val map = listOf(
            "..#..",
            "..#..",
            "@.#..",
            ".....",
            ".....",
        )
        val expected = listOf(
            "002TT",
            "002TT",
            "00022",
            "00000",
            "00000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the far wall of a walled-in corner has half cover`() {
        // Given
        val map = listOf(
            "@#",
            "##",
        )
        val expected = listOf(
            "00",
            "02",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a block of wall beside the attacker in the map's corner hides its own far side`() {
        // Given
        val map = listOf(
            "@##",
            ".##",
            "...",
        )
        val expected = listOf(
            "00T",
            "02T",
            "025",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walls beside the attacker and beside its lines of sight give no cover`() {
        // Given
        val map = listOf(
            "#@#",
            "...",
            "#.#",
        )
        val expected = listOf(
            "000",
            "000",
            "000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `four pillars give three-quarters cover on the diagonals behind them`() {
        // Given
        val map = listOf(
            "..@..",
            ".#.#.",
            ".....",
            ".#.#.",
            ".....",
        )
        val expected = listOf(
            "00000",
            "20002",
            "52025",
            "20002",
            "52025",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two walls ahead and two to the side each shadow the squares behind them`() {
        // Given
        val map = listOf(
            "@.....",
            "..##..",
            "......",
            ".#..#.",
            "......",
        )
        val expected = listOf(
            "000000",
            "000222",
            "00225T",
            "00202T",
            "022025",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall on the diagonal and one past it give three-quarters cover between their shadows`() {
        // Given
        val map = listOf(
            "@..",
            ".#.",
            "..#",
            "#..",
        )
        val expected = listOf(
            "000",
            "002",
            "025",
            "022",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall two squares long down from the map's edge hides the squares behind it`() {
        // Given
        val map = listOf(
            "@.#.",
            "..#.",
            "#...",
            "....",
        )
        val expected = listOf(
            "000T",
            "002T",
            "0022",
            "2000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `along a diagonal wall the walls behind the first have three-quarters cover`() {
        // Given
        val map = listOf(
            "....@",
            "...#.",
            "..#..",
            ".#...",
            ".....",
        )
        val expected = listOf(
            "00000",
            "00200",
            "02520",
            "25200",
            "52000",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ruin of broken walls gives every kind of cover`() {
        // Given
        val map = listOf(
            "...#..#",
            ".@.....",
            "....#.#",
            "....#.#",
            "..##...",
            ".##.#.#",
        )
        val expected = listOf(
            "0000220",
            "0000000",
            "0000022",
            "00002TT",
            "00025TT",
            "005TTTT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }
}
