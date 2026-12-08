package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.aMoveOn
import kotlin.test.Test
import kotlin.test.assertEquals

// A move is drawn on its map: @ the mover, # a wall, ~ difficult terrain, o another creature. What it reaches is drawn
// over the map as the 5-foot steps spent to end on each square: 1 for 5 feet, 2 for 10.
class ReachBlockedTest {
    @Test
    fun `a mover passes through another creature but cannot end its move there`() {
        // Given
        val map = listOf("@o..")
        val expected = listOf("@o23")

        // When
        val actual = aMoveOn(map, feet = 15).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover passes through two creatures in a row`() {
        // Given
        val map = listOf("@oo.")
        val expected = listOf("@oo3")

        // When
        val actual = aMoveOn(map, feet = 15).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature standing in difficult terrain costs 10 feet to pass`() {
        // Given
        val map = listOf("@o..")
        val expected = listOf("@o3.")

        // When
        val actual = aMoveOn(map, feet = 15, alsoDifficult = setOf(Square(1, 0))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover between a creature and the edge of the map has nowhere to end`() {
        // Given
        val map = listOf("o@")
        val expected = listOf("o@")

        // When
        val actual = aMoveOn(map, feet = 5).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall stops a walker`() {
        // Given
        val map = listOf("@#..")
        val expected = listOf("@#..")

        // When
        val actual = aMoveOn(map, feet = 15).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square the mover cannot enter stops it though it is no wall`() {
        // Given
        val map = listOf("@...")
        val expected = listOf("@...")

        // When
        val actual = aMoveOn(map, feet = 15, alsoBlocked = setOf(Square(1, 0))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `squares behind a creature are reached through it and not through a wall`() {
        // Given
        val map = listOf(
            "@o.",
            ".#.",
        )
        val expected = listOf(
            "@o2",
            ".#2",
        )

        // When
        val actual = aMoveOn(map, feet = 10, alsoBlocked = setOf(Square(0, 1))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two squares that cannot be entered and are no walls leave the diagonal between them open`() {
        // Given
        val map = listOf(
            "@.",
            "..",
        )
        val expected = listOf(
            "@.",
            ".1",
        )

        // When
        val actual = aMoveOn(map, feet = 5, alsoBlocked = setOf(Square(1, 0), Square(0, 1))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover leaves a start square that it could not enter`() {
        // Given
        val map = listOf("@..")
        val expected = listOf("@12")

        // When
        val actual = aMoveOn(map, feet = 10, alsoBlocked = setOf(Square(0, 0))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover leaving a start square it could not enter pays for difficult terrain as ever`() {
        // Given
        val map = listOf("@~.")
        val expected = listOf("@23")

        // When
        val actual = aMoveOn(map, feet = 15, alsoBlocked = setOf(Square(0, 0))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover leaves a start square it could not enter in all eight directions`() {
        // Given
        val map = listOf(
            "...",
            ".@.",
            "...",
        )
        val expected = listOf(
            "111",
            "1@1",
            "111",
        )

        // When
        val actual = aMoveOn(map, feet = 5, alsoBlocked = setOf(Square(1, 1))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover on a start square it could not enter still cannot cut a wall corner`() {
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
        val actual = aMoveOn(map, feet = 5, alsoBlocked = setOf(Square(0, 0))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover that enters walls walks along them at 5 feet a square`() {
        // Given
        val map = listOf("@##")
        val expected = listOf("@12")

        // When
        val actual = aMoveOn(map, feet = 10, entersWalls = true).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover that enters walls walks down them at 5 feet a square`() {
        // Given
        val map = listOf(
            "@",
            "#",
            "#",
        )
        val expected = listOf(
            "@",
            "1",
            "2",
        )

        // When
        val actual = aMoveOn(map, feet = 10, entersWalls = true).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover that enters walls steps diagonally into one beside open ground`() {
        // Given
        val map = listOf(
            "@##",
            ".##",
        )
        val expected = listOf(
            "@12",
            "112",
        )

        // When
        val actual = aMoveOn(map, feet = 10, entersWalls = true).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover that enters walls still cannot cut the corner between two`() {
        // Given
        val map = listOf(
            "@#",
            "#.",
        )
        val expected = listOf(
            "@1",
            "12",
        )

        // When
        val actual = aMoveOn(map, feet = 30, entersWalls = true).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover that enters walls needs 10 feet to get past the corner between two`() {
        // Given
        val map = listOf(
            "@#",
            "#.",
        )
        val expected = listOf(
            "@1",
            "1.",
        )

        // When
        val actual = aMoveOn(map, feet = 5, entersWalls = true).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a squeezing mover that enters walls cuts the corner between two`() {
        // Given
        val map = listOf(
            "@#",
            "#.",
        )
        val expected = listOf(
            "@1",
            "11",
        )

        // When
        val actual = aMoveOn(map, feet = 5, squeeze = true, entersWalls = true).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover that enters the wall to its right and not the one below cannot cut their corner`() {
        // Given
        val map = listOf(
            "@#",
            "#.",
        )
        val expected = listOf(
            "@1",
            "#.",
        )

        // When
        val actual = aMoveOn(map, feet = 5, entersWalls = true, alsoBlocked = setOf(Square(0, 1))).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover that enters the wall below and not the one to its right cannot cut their corner`() {
        // Given
        val map = listOf(
            "@#",
            "#.",
        )
        val expected = listOf(
            "@#",
            "1.",
        )

        // When
        val actual = aMoveOn(map, feet = 5, entersWalls = true, alsoBlocked = setOf(Square(1, 0))).spent()

        // Then
        assertEquals(expected, actual)
    }
}
