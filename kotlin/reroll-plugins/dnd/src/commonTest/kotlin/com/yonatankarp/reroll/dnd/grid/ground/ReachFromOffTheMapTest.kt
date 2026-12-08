package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.aMoveOn
import kotlin.test.Test
import kotlin.test.assertEquals

// A mover that starts past the map's right or bottom edge, so no @ is drawn. Its map is drawn with # a wall and
// ~ difficult terrain, and what it reaches is drawn over the map as the 5-foot steps spent to end on each square.
class ReachFromOffTheMapTest {
    @Test
    fun `a mover starting past the right edge walks onto the map`() {
        // Given
        val map = listOf("...")
        val expected = listOf(".21")

        // When
        val actual = aMoveOn(map, feet = 10, from = Square(3, 0)).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover starting past the right edge steps diagonally onto either row`() {
        // Given
        val map = listOf(
            "...",
            "...",
        )
        val expected = listOf(
            ".21",
            ".21",
        )

        // When
        val actual = aMoveOn(map, feet = 10, from = Square(3, 1)).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover starting past the bottom right corner steps onto the corner square alone`() {
        // Given
        val map = listOf(
            "...",
            "...",
        )
        val expected = listOf(
            "...",
            "..1",
        )

        // When
        val actual = aMoveOn(map, feet = 5, from = Square(3, 2)).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover starting two squares past the edge cannot walk the square between`() {
        // Given
        val map = listOf(
            "...",
            "...",
        )
        val expected = listOf(
            "...",
            "...",
        )

        // When
        val actual = aMoveOn(map, feet = 10, from = Square(4, 0)).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover starting past the edge beside a wall steps onto the open square`() {
        // Given
        val map = listOf(
            "..#",
            "...",
        )
        val expected = listOf(
            ".2#",
            ".21",
        )

        // When
        val actual = aMoveOn(map, feet = 10, from = Square(3, 0)).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover starting past the edge cannot enter difficult terrain on 5 feet`() {
        // Given
        val map = listOf("..~")
        val expected = listOf("..~")

        // When
        val actual = aMoveOn(map, feet = 5, from = Square(3, 0)).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover starting past the edge enters difficult terrain on 10 feet`() {
        // Given
        val map = listOf("..~")
        val expected = listOf("..2")

        // When
        val actual = aMoveOn(map, feet = 10, from = Square(3, 0)).spent()

        // Then
        assertEquals(expected, actual)
    }
}
