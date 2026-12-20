package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.coverOn
import kotlin.test.Test
import kotlin.test.assertEquals

// A wall that meets the map's edge closes the edge too: past the edge counts as wall, so a line along the edge is
// stopped where the square inside it is wall. A map is drawn with @ on the attacker and # on a wall; the cover each
// square has from the attacker is drawn in its place: 0 none, 2 half, 5 three-quarters, T total.
class CoverMapEdgeTest {
    @Test
    fun `a wall down from the top edge hides the top row behind it`() {
        // Given
        val map = listOf(
            "..@.#...",
            "....#...",
            "....#...",
            "........",
        )
        val expected = listOf(
            "00000TTT",
            "00002TTT",
            "00002TTT",
            "000025TT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall up from the bottom edge hides the bottom row behind it`() {
        // Given
        val map = listOf(
            "........",
            "....#...",
            "....#...",
            "..@.#...",
        )
        val expected = listOf(
            "000025TT",
            "00002TTT",
            "00002TTT",
            "00000TTT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall out from the left edge hides the left column behind it`() {
        // Given
        val map = listOf(
            "......",
            "......",
            "@.....",
            "......",
            "####..",
            "......",
            "......",
        )
        val expected = listOf(
            "000000",
            "000000",
            "000000",
            "000000",
            "022222",
            "TTTTT5",
            "TTTTTT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall out from the right edge hides the right column behind it`() {
        // Given
        val map = listOf(
            "......",
            "......",
            ".....@",
            "......",
            "..####",
            "......",
            "......",
        )
        val expected = listOf(
            "000000",
            "000000",
            "000000",
            "000000",
            "222220",
            "5TTTTT",
            "TTTTTT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `from each of the map's corners a wall that meets the edge hides the edge behind it`() {
        // Given
        val maps = listOf(
            listOf("@..#..", "...#..", "......"),
            listOf("..#..@", "..#...", "......"),
            listOf("......", "...#..", "@..#.."),
            listOf("......", "..#...", "..#..@"),
        )
        val expected = listOf(
            listOf("0000TT", "0002TT", "000222"),
            listOf("TT0000", "TT2000", "222000"),
            listOf("000222", "0002TT", "0000TT"),
            listOf("222000", "TT2000", "TT0000"),
        )

        // When
        val actual = maps.map { coverOn(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall square alone on any edge leaves the squares past it half cover`() {
        // Given
        val maps = listOf(
            listOf("..@.#...", "........", "........"),
            listOf("........", "........", "..@.#..."),
            listOf("@..", "...", "#..", "...", "..."),
            listOf("..@", "...", "..#", "...", "..."),
        )
        val expected = listOf(
            listOf("00000222", "00000000", "00000000"),
            listOf("00000000", "00000000", "00000222"),
            listOf("000", "000", "000", "200", "200"),
            listOf("000", "000", "000", "002", "002"),
        )

        // When
        val actual = maps.map { coverOn(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall that stops short of the edge leaves the line along the edge open`() {
        // Given
        val maps = listOf(
            listOf("..@.....", "....#...", "....#...", "........"),
            listOf("......", "......", "@.....", "......", ".####.", "......", "......"),
        )
        val expected = listOf(
            listOf("00000000", "00000220", "00002T52", "000025TT"),
            listOf("000000", "000000", "000000", "000000", "002222", "02TTTT", "025TTT"),
        )

        // When
        val actual = maps.map { coverOn(it) }

        // Then
        assertEquals(expected, actual)
    }
}
