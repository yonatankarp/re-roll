package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.drawn
import com.yonatankarp.reroll.dnd.grid.gridOf
import com.yonatankarp.reroll.dnd.grid.squaresOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Lights fixed on a map, drawn on it: # a wall, x Darkness, d Dim Light, . Bright Light, and a digit where a light
// stands. What a map lit by them is drawn as the light on each square: B Bright, D Dim, X Darkness, # a wall.

private fun aMapLitBy(rows: List<String>, vararg lights: Pair<Char, Pair<Int, Int>>): List<String> {
    val grid = gridOf(rows)
    val walls = squaresOf(rows, "#").toSet()
    val sources = lights.map { (mark, feet) -> LightSource(squaresOf(rows, mark.toString()).single(), feet.first, feet.second) }
    val ground = Terrain(
        grid, Walls(walls, emptySet()), emptySet(), emptySet(), emptySet(),
        dim = squaresOf(rows, "d").toSet(), dark = squaresOf(rows, "x").toSet() + lights.flatMap { squaresOf(rows, it.first.toString()) },
    ).litBy(sources)
    return drawn(grid) { square: Square ->
        when {
            square in walls -> '#'
            else -> when (ground.light(square)) {
                Light.Bright -> 'B'
                Light.Dim -> 'D'
                Light.Dark -> 'X'
            }
        }
    }
}

class FixedLightsTest {
    @Test
    fun `a brazier lights bright within its bright feet and dim within its dim feet past them`() {
        // Given
        val map = listOf("1xxxxxx")
        val expected = listOf("BBBDDXX")

        // When
        val actual = aMapLitBy(map, '1' to (10 to 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall casts a shadow the brazier's light does not reach past`() {
        // Given
        val map = listOf(
            "xx#xx",
            "1x#xx",
            "xx#xx",
        )
        val expected = listOf(
            "BB#XX",
            "BB#XX",
            "BB#XX",
        )

        // When
        val actual = aMapLitBy(map, '1' to (20 to 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where two lights overlap the brighter one wins`() {
        // Given
        val map = listOf("1xxxxx2")
        val expected = listOf("BDDDBBB")

        // When
        val actual = aMapLitBy(map, '1' to (0 to 20), '2' to (10 to 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light dims no square the map lights more brightly itself`() {
        // Given
        val map = listOf("1..dd")
        val expected = listOf("BBBDD")

        // When
        val actual = aMapLitBy(map, '1' to (0 to 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light raises a dim square of the map to bright within its bright feet`() {
        // Given
        val map = listOf("1ddd")
        val expected = listOf("BBDD")

        // When
        val actual = aMapLitBy(map, '1' to (5 to 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light of no feet lights only its own square`() {
        // Given
        val map = listOf("1xx")
        val expected = listOf("BXX")

        // When
        val actual = aMapLitBy(map, '1' to (0 to 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light that sheds less than no feet of bright light, or of dim light, is refused`() {
        // Given
        val expected = List(2) { "A light sheds no feet of light or more" }

        // When
        val actual = listOf(Square(0, 0) to (-5 to 0), Square(0, 0) to (0 to -5)).map { (at, feet) ->
            assertFailsWith<IllegalArgumentException> { LightSource(at, feet.first, feet.second) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
