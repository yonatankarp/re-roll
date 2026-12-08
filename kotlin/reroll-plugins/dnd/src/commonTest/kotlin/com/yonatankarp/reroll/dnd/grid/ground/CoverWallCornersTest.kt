package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.coverOn
import com.yonatankarp.reroll.dnd.grid.ground.Walls.Corner
import kotlin.test.Test
import kotlin.test.assertEquals

// A map is drawn with @ on the attacker and # on a wall.
// The cover each square has from the attacker is drawn in its place: 0 none, 2 half, 5 three-quarters, T total.
class CoverWallCornersTest {
    @Test
    fun `two walls meeting beside the attacker leave the diagonal in plain sight whichever way they face`() {
        // Given
        val table = listOf(
            listOf("@#.", "#..", "...") to listOf("002", "000", "200"),
            listOf(".#@", "..#", "...") to listOf("200", "000", "002"),
            listOf("...", "#..", "@#.") to listOf("200", "000", "002"),
            listOf("...", "..#", ".#@") to listOf("002", "000", "200"),
        )
        val expected = table.map { (_, cover) -> cover }

        // When
        val actual = table.map { (map, _) -> coverOn(map) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opening the corner beside the attacker changes no cover`() {
        // Given
        val table = listOf(
            Triple(listOf("@#.", "#..", "..."), Corner(1, 1), listOf("002", "000", "200")),
            Triple(listOf(".#@", "..#", "..."), Corner(2, 1), listOf("200", "000", "002")),
            Triple(listOf("...", "#..", "@#."), Corner(1, 2), listOf("200", "000", "002")),
            Triple(listOf("...", "..#", ".#@"), Corner(2, 2), listOf("002", "000", "200")),
        )
        val expected = table.map { (_, _, cover) -> cover }

        // When
        val actual = table.map { (map, corner, _) -> coverOn(map, openCorners = setOf(corner)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a diagonal line of walls gives total cover to what lies behind it`() {
        // Given
        val map = listOf(
            "@..#....",
            "..#.....",
            ".#......",
            "#.......",
        )
        val expected = listOf(
            "00002222",
            "00022222",
            "005TTTTT",
            "02TTTTTT",
        )

        // When
        val actual = coverOn(map)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a diagonal line of walls with every corner opened gives three-quarters cover at most`() {
        // Given
        val map = listOf(
            "@..#....",
            "..#.....",
            ".#......",
            "#.......",
        )
        val expected = listOf(
            "00002222",
            "00022222",
            "00255555",
            "02525555",
        )

        // When
        val actual = coverOn(map, openCorners = setOf(Corner(3, 1), Corner(2, 2), Corner(1, 3)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one opened corner lets lines through to the squares behind it alone`() {
        // Given
        val map = listOf(
            "@..#....",
            "..#.....",
            ".#......",
            "#.......",
        )
        val expected = listOf(
            "00002222",
            "00022222",
            "00255TTT",
            "0252555T",
        )

        // When
        val actual = coverOn(map, openCorners = setOf(Corner(2, 2)))

        // Then
        assertEquals(expected, actual)
    }
}
