package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Walls.Corner
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.squaresOf
import com.yonatankarp.reroll.dnd.grid.terrainOf
import kotlin.test.Test
import kotlin.test.assertEquals

// Corners opened round by round, each round from the ground the round before opened: # walls, P the party's start
// squares, F the foes'.
class OpeningCornersRoundsTest {
    @Test
    fun `every corner of a diagonal wall between the party and a foe is opened`() {
        // Given
        val map = listOf(
            "P..#.",
            "..#..",
            ".#...",
            "#...F",
        )
        val expected = setOf(Corner(3, 1), Corner(2, 2), Corner(1, 3))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `corners are opened round by round until the party can walk to a foe`() {
        // Given
        val map = listOf(
            "P#.",
            "#.#",
            ".#F",
        )
        val expected = setOf(Corner(1, 1), Corner(2, 1), Corner(1, 2), Corner(2, 2))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a third round opens the corner the second round led to and no more`() {
        // Given
        val map = listOf(
            "P#..",
            "#.#.",
            ".#.#",
            "..#F",
        )
        val expected = setOf(Corner(1, 1), Corner(2, 1), Corner(1, 2), Corner(2, 2), Corner(3, 3))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second round opens the corner the first round led to`() {
        // Given
        val map = listOf(
            "P#F#",
            "#.#.",
        )
        val expected = setOf(Corner(1, 1), Corner(2, 1))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every corner leading out of the party ground is opened, not only the one towards a foe`() {
        // Given
        val map = listOf(
            "F#.",
            "#P#",
            ".#F",
        )
        val expected = setOf(Corner(1, 1), Corner(2, 1), Corner(1, 2), Corner(2, 2))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each of the party opens the corner beside it`() {
        // Given
        val map = listOf(
            "P#.",
            "#F#",
            ".#P",
        )
        val expected = setOf(Corner(1, 1), Corner(2, 2))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two of the party at the top and the bottom each open their corner`() {
        // Given
        val map = listOf(
            "P#.",
            "#..",
            "..F",
            "#..",
            "P#.",
        )
        val expected = setOf(Corner(1, 1), Corner(1, 4))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two of the party on either side of a foe each open their corner`() {
        // Given
        val map = listOf(
            "P#",
            "#F",
            "P#",
        )
        val expected = setOf(Corner(1, 1), Corner(1, 2))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the corner beside the second of the party is opened`() {
        // Given
        val map = listOf(
            "PP#",
            "##F",
        )
        val expected = setOf(Corner(2, 1))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the corner opened is the one where the walls meet, however far along the map`() {
        // Given
        val table = listOf(
            listOf("P.......#F", ".......#..") to setOf(Corner(8, 1)),
            listOf("P......#F", "......#..") to setOf(Corner(7, 1)),
        )
        val expected = table.map { (_, opened) -> opened }

        // When
        val actual = table.map { (map, _) ->
            terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rounds go on across a map of pinched corners until the foe is reached`() {
        // Given
        val map = listOf(
            "P#.#.",
            "#.#.#",
            ".#.#F",
        )
        val expected = setOf(
            Corner(1, 1), Corner(2, 1), Corner(1, 2), Corner(2, 2),
            Corner(3, 1), Corner(3, 2), Corner(4, 1), Corner(4, 2),
        )

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ring of walls is opened at every corner of it`() {
        // Given
        val map = listOf(
            "P.#..",
            ".#.#.",
            "#...#",
            ".#.#.",
            "..#F.",
        )
        val expected = setOf(
            Corner(2, 1), Corner(1, 2), Corner(3, 1), Corner(4, 2),
            Corner(1, 3), Corner(4, 3), Corner(2, 4), Corner(3, 4),
        )

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the road needs no corner opened`() {
        // Given
        val map = ROAD.marked('P', Square(2, 5)).marked('F', Square(9, 5))
        val expected = emptySet<Corner>()

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }
}
