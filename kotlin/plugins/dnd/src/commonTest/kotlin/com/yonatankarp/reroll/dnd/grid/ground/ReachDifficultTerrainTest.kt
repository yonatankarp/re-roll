package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.aMoveOn
import kotlin.test.Test
import kotlin.test.assertEquals

// A move is drawn on its map: @ the mover, # a wall, ~ difficult terrain, o another creature. What it reaches is drawn
// over the map as the 5-foot steps spent to end on each square: 1 for 5 feet, 2 for 10.
class ReachDifficultTerrainTest {
    @Test
    fun `entering difficult terrain costs 10 feet and open ground after it 5`() {
        // Given
        val map = listOf("@~~.")
        val table = listOf(
            5 to listOf("@~~."),
            10 to listOf("@2~."),
            15 to listOf("@2~."),
            20 to listOf("@24."),
            25 to listOf("@245"),
            30 to listOf("@245"),
        )
        val expected = table.map { (_, spent) -> spent }

        // When
        val actual = table.map { (feet, _) -> aMoveOn(map, feet).spent() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover with 5 feet left cannot enter difficult terrain`() {
        // Given
        val map = listOf("@.~.")
        val expected = listOf("@1~.")

        // When
        val actual = aMoveOn(map, feet = 10).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover with 10 feet left enters difficult terrain`() {
        // Given
        val map = listOf("@.~.")
        val expected = listOf("@13.")

        // When
        val actual = aMoveOn(map, feet = 15).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `squares past a strip of difficult terrain cost what the cheapest way round or through costs`() {
        // Given
        val map = listOf(
            "@~.",
            ".~.",
            "...",
        )
        val expected = listOf(
            "@23",
            "123",
            "223",
        )

        // When
        val actual = aMoveOn(map, feet = 15).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `squares at the same cost are found in the order the squares they are reached from were`() {
        // Given
        val map = listOf(
            "@~.",
            ".~.",
            "...",
        )
        val expected = listOf(
            "@bf",
            "acg",
            "deh",
        )

        // When
        val actual = aMoveOn(map, feet = 15).found()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a difficult square beside the mover costs 10 feet while the open ones cost 5`() {
        // Given
        val map = listOf(
            "...",
            ".~.",
            "@..",
        )
        val expected = listOf(
            "22.",
            "122",
            "@12",
        )

        // When
        val actual = aMoveOn(map, feet = 10).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover ringed by difficult terrain goes nowhere on 5 feet`() {
        // Given
        val map = listOf(
            "~~~",
            "~@~",
            "~~~",
        )
        val expected = listOf(
            "~~~",
            "~@~",
            "~~~",
        )

        // When
        val actual = aMoveOn(map, feet = 5).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover ringed by difficult terrain reaches each neighbour on 10 feet`() {
        // Given
        val map = listOf(
            "~~~",
            "~@~",
            "~~~",
        )
        val expected = listOf(
            "222",
            "2@2",
            "222",
        )

        // When
        val actual = aMoveOn(map, feet = 10).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a band of difficult terrain two squares wide costs 10 feet a square to cross`() {
        // Given
        val map = listOf(
            "@.~~..",
            ".#~~#.",
            "..~~..",
        )
        val expected = listOf(
            "@135..",
            "1#35#.",
            "2245..",
        )

        // When
        val actual = aMoveOn(map, feet = 25).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step costs what the ground entered costs and not the ground left`() {
        // Given
        val map = listOf(
            "@~....",
            "~~....",
            "......",
        )
        val expected = listOf(
            "@234..",
            "2234..",
            "3334..",
        )

        // When
        val actual = aMoveOn(map, feet = 20).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the path through a band of difficult terrain is the cheapest one`() {
        // Given
        val map = listOf(
            "@.~~..",
            ".#~~#.",
            "..~~..",
        )
        val expected = listOf(
            "@1~~..",
            ".#2~#.",
            "..~3..",
        )

        // When
        val actual = aMoveOn(map, feet = 25).pathTo(Square(3, 2))

        // Then
        assertEquals(expected, actual)
    }
}
