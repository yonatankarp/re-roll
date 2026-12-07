package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.ground.Walls.Corner
import com.yonatankarp.reroll.dnd.grid.squaresOf
import com.yonatankarp.reroll.dnd.grid.terrainOf
import kotlin.test.Test
import kotlin.test.assertEquals

// The wall corners a fight opens so its party is not boxed in: # walls, P the party's start squares, F the foes'.
class OpeningCornersTest {
    @Test
    fun `the corner between the party and a foe is opened`() {
        // Given
        val map = listOf(
            "P#",
            "#F",
        )
        val expected = setOf(Corner(1, 1))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the corner is opened whichever way the two walls face`() {
        // Given
        val table = listOf(
            listOf("P#", "#F") to setOf(Corner(1, 1)),
            listOf("F..", "#..", "P#.") to setOf(Corner(1, 2)),
            listOf("..F", "..#", ".#P") to setOf(Corner(2, 2)),
            listOf("#P", "F#") to setOf(Corner(1, 1)),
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
    fun `nothing is opened when the party can already walk to a foe`() {
        // Given
        val map = listOf(
            "P.",
            ".F",
        )
        val expected = emptySet<Corner>()

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is opened when there is no foe`() {
        // Given
        val map = listOf(
            "P#",
            "#.",
        )
        val expected = emptySet<Corner>()

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party shut off by a whole wall stays shut off`() {
        // Given
        val map = listOf(
            "P#F",
        )
        val expected = emptySet<Corner>()

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walls that fill the corner leave no corner to open`() {
        // Given
        val map = listOf(
            "P#.",
            "##.",
            "..F",
        )
        val expected = emptySet<Corner>()

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall from edge to edge is not opened`() {
        // Given
        val map = listOf(
            "##.#F",
            "#P.#.",
        )
        val expected = emptySet<Corner>()

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party walled in on two sides by whole walls stays walled in`() {
        // Given
        val map = listOf(
            "P.#F",
            "###.",
            "F#..",
        )
        val expected = emptySet<Corner>()

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a corner elsewhere stays closed when the party can walk to a foe`() {
        // Given
        val map = listOf(
            ".#P",
            "#..",
            "F..",
        )
        val expected = emptySet<Corner>()

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is opened for a second foe once the first can be reached`() {
        // Given
        val map = listOf(
            "P.F",
            "..#",
            ".#F",
        )
        val expected = emptySet<Corner>()

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the corner leading out is opened though the foe is past another wall`() {
        // Given
        val map = listOf(
            "P#F",
            "#..",
        )
        val expected = setOf(Corner(1, 1))

        // When
        val actual = terrainOf(map).opening(squaresOf(map, "P"), squaresOf(map, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }
}
