package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.aMoveOn
import com.yonatankarp.reroll.dnd.grid.ground.Walls.Corner
import kotlin.test.Test
import kotlin.test.assertEquals

// Which corner opens which pair of walls, and lines of walls with corners opened. A move is drawn on its map: @ the
// mover and # a wall. What it reaches is drawn over the map as the 5-foot steps spent to end on each square.
class ReachOpenedCornersTest {
    @Test
    fun `walls to the right and below close only the diagonal between them`() {
        // Given
        val map = listOf(
            "...",
            ".@#",
            ".#.",
        )
        val expected = listOf(
            "111",
            "1@#",
            "1#.",
        )

        // When
        val actual = aMoveOn(map, feet = 5).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opening the corner where the two walls meet opens the diagonal`() {
        // Given
        val map = listOf(
            "...",
            ".@#",
            ".#.",
        )
        val expected = listOf(
            "111",
            "1@#",
            "1#1",
        )

        // When
        val actual = aMoveOn(map, feet = 5, openCorners = setOf(Corner(2, 2))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opening a corner where the two walls do not meet leaves the diagonal closed`() {
        // Given
        val table = listOf(
            aMoveOn(listOf("...", ".@#", ".#."), feet = 5, openCorners = setOf(Corner(1, 1))) to
                listOf("111", "1@#", "1#."),
            aMoveOn(listOf("...", ".@#", ".#."), feet = 5, openCorners = setOf(Corner(2, 1))) to
                listOf("111", "1@#", "1#."),
            aMoveOn(listOf("...", ".@#", ".#."), feet = 5, openCorners = setOf(Corner(1, 2))) to
                listOf("111", "1@#", "1#."),
            aMoveOn(listOf("...", ".@#", ".#."), feet = 5, openCorners = setOf(Corner(3, 3))) to
                listOf("111", "1@#", "1#."),
        )
        val expected = table.map { (_, spent) -> spent }

        // When
        val actual = table.map { (move, _) -> move.spent() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pair of walls is opened by the corner where the pair meets`() {
        // Given
        val table = listOf(
            aMoveOn(listOf(".#.", "#@.", "..."), feet = 5, openCorners = setOf(Corner(1, 1))) to
                listOf("1#1", "#@1", "111"),
            aMoveOn(listOf(".#.", ".@#", "..."), feet = 5, openCorners = setOf(Corner(2, 1))) to
                listOf("1#1", "1@#", "111"),
            aMoveOn(listOf("...", "#@.", ".#."), feet = 5, openCorners = setOf(Corner(1, 2))) to
                listOf("111", "#@1", "1#1"),
        )
        val expected = table.map { (_, spent) -> spent }

        // When
        val actual = table.map { (move, _) -> move.spent() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pair of walls is not opened by the corner on the far side of the mover`() {
        // Given
        val table = listOf(
            aMoveOn(listOf(".#.", "#@.", "..."), feet = 5, openCorners = setOf(Corner(2, 2))) to
                listOf(".#1", "#@1", "111"),
            aMoveOn(listOf(".#.", ".@#", "..."), feet = 5, openCorners = setOf(Corner(1, 1))) to
                listOf("1#.", "1@#", "111"),
            aMoveOn(listOf("...", "#@.", ".#."), feet = 5, openCorners = setOf(Corner(2, 2))) to
                listOf("111", "#@1", ".#1"),
        )
        val expected = table.map { (_, spent) -> spent }

        // When
        val actual = table.map { (move, _) -> move.spent() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a diagonal line of walls keeps a walker on its side`() {
        // Given
        val map = listOf(
            "@.#..",
            ".#...",
            "#....",
        )
        val expected = listOf(
            "@1#..",
            "1#...",
            "#....",
        )

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one opened corner lets the walker through to the rest of the map`() {
        // Given
        val map = listOf(
            "@.#..",
            ".#...",
            "#....",
        )
        val expected = listOf(
            "@1#34",
            "1#234",
            "#3334",
        )

        // When
        val actual = aMoveOn(map, feet = 30, openCorners = setOf(Corner(2, 1))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the path through an opened corner passes between the two walls`() {
        // Given
        val map = listOf(
            "@.#..",
            ".#...",
            "#....",
        )
        val expected = listOf(
            "@1#..",
            ".#23.",
            "#...4",
        )

        // When
        val actual = aMoveOn(map, feet = 30, openCorners = setOf(Corner(2, 1))).pathTo(Square(4, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with two corners opened each square is reached through the nearer one`() {
        // Given
        val map = listOf(
            "@.#..",
            ".#...",
            "#....",
        )
        val expected = listOf(
            "@1#34",
            "1#234",
            "#2334",
        )

        // When
        val actual = aMoveOn(map, feet = 30, openCorners = setOf(Corner(1, 2), Corner(2, 1))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a squeezing mover crosses a diagonal line of walls anywhere`() {
        // Given
        val map = listOf(
            "@.#..",
            ".#...",
            "#....",
        )
        val expected = listOf(
            "@1#34",
            "1#234",
            "#2334",
        )

        // When
        val actual = aMoveOn(map, feet = 30, squeeze = true).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `squares past a diagonal wall are found in the order of the corners squeezed through`() {
        // Given
        val map = listOf(
            "@.#..",
            ".#...",
            "#....",
        )
        val expected = listOf(
            "@b#fi",
            "a#dgj",
            "#cehk",
        )

        // When
        val actual = aMoveOn(map, feet = 30, squeeze = true).found()

        // Then
        assertEquals(expected, actual)
    }
}
