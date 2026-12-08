package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.aMoveOn
import com.yonatankarp.reroll.dnd.grid.ground.Walls.Corner
import kotlin.test.Test
import kotlin.test.assertEquals

// Diagonal steps between two walls that meet at a corner. A move is drawn on its map: @ the mover, # a wall and
// ~ difficult terrain. What it reaches is drawn over the map as the 5-foot steps spent to end on each square.
class ReachWallCornersTest {
    @Test
    fun `a walker cannot step diagonally between two walls that meet at a corner`() {
        // Given
        val map = listOf(
            "@#",
            "#.",
        )
        val expected = listOf(
            "@#",
            "#.",
        )

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a squeezing mover steps between two walls that meet at a corner`() {
        // Given
        val map = listOf(
            "@#",
            "#.",
        )
        val expected = listOf(
            "@#",
            "#1",
        )

        // When
        val actual = aMoveOn(map, feet = 30, squeeze = true).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walker steps between two walls through a corner that was opened`() {
        // Given
        val map = listOf(
            "@#",
            "#.",
        )
        val expected = listOf(
            "@#",
            "#1",
        )

        // When
        val actual = aMoveOn(map, feet = 30, openCorners = setOf(Corner(1, 1))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall on one side of a diagonal step does not stop it`() {
        // Given
        val map = listOf(
            "@#",
            "..",
        )
        val expected = listOf(
            "@#",
            "11",
        )

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall on the other side of a diagonal step does not stop it`() {
        // Given
        val map = listOf(
            "@.",
            "#.",
        )
        val expected = listOf(
            "@1",
            "#1",
        )

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `difficult terrain past a wall corner is as far out of reach as open ground`() {
        // Given
        val map = listOf(
            "@#",
            "#~",
        )
        val expected = listOf(
            "@#",
            "#~",
        )

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a squeezed step into difficult terrain costs 10 feet`() {
        // Given
        val map = listOf(
            "@#",
            "#~",
        )
        val expected = listOf(
            "@#",
            "#2",
        )

        // When
        val actual = aMoveOn(map, feet = 30, squeeze = true).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step through an opened corner into difficult terrain costs 10 feet`() {
        // Given
        val map = listOf(
            "@#",
            "#~",
        )
        val expected = listOf(
            "@#",
            "#2",
        )

        // When
        val actual = aMoveOn(map, feet = 30, openCorners = setOf(Corner(1, 1))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a squeezed step up and left into difficult terrain costs 10 feet`() {
        // Given
        val map = listOf(
            "~#",
            "#@",
        )
        val expected = listOf(
            "2#",
            "#@",
        )

        // When
        val actual = aMoveOn(map, feet = 30, squeeze = true).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall corner stops the diagonal step whichever way it faces`() {
        // Given
        val table = listOf(
            aMoveOn(listOf("@#", "#."), feet = 30) to
                listOf("@#", "#."),
            aMoveOn(listOf(".#", "#@"), feet = 5) to
                listOf(".#", "#@"),
            aMoveOn(listOf("#@", ".#"), feet = 5) to
                listOf("#@", ".#"),
            aMoveOn(listOf("#.", "@#"), feet = 5) to
                listOf("#.", "@#"),
        )
        val expected = table.map { (_, spent) -> spent }

        // When
        val actual = table.map { (move, _) -> move.spent() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opened corner lets the diagonal step through whichever way it faces`() {
        // Given
        val table = listOf(
            aMoveOn(listOf("@#", "#."), feet = 30, openCorners = setOf(Corner(1, 1))) to
                listOf("@#", "#1"),
            aMoveOn(listOf(".#", "#@"), feet = 5, openCorners = setOf(Corner(1, 1))) to
                listOf("1#", "#@"),
            aMoveOn(listOf("#@", ".#"), feet = 5, openCorners = setOf(Corner(1, 1))) to
                listOf("#@", "1#"),
            aMoveOn(listOf("#.", "@#"), feet = 5, openCorners = setOf(Corner(1, 1))) to
                listOf("#1", "@#"),
        )
        val expected = table.map { (_, spent) -> spent }

        // When
        val actual = table.map { (move, _) -> move.spent() }

        // Then
        assertEquals(expected, actual)
    }
}
