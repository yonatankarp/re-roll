package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.aMoveOn
import kotlin.test.Test
import kotlin.test.assertEquals

// A move is drawn on its map: @ the mover, # a wall, ~ difficult terrain, o another creature. What it reaches is drawn
// over the map as the 5-foot steps spent to end on each square: 1 for 5 feet, 2 for 10.
class ReachTest {
    @Test
    fun `a move of 5 feet reaches the eight squares around the mover`() {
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
        val actual = aMoveOn(map, feet = 5).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the squares around the mover are found a column at a time from the left`() {
        // Given
        val map = listOf(
            "...",
            ".@.",
            "...",
        )
        val expected = listOf(
            "adf",
            "b@g",
            "ceh",
        )

        // When
        val actual = aMoveOn(map, feet = 5).found()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square is reached only with the 5 feet it costs`() {
        // Given
        val map = listOf(
            "...",
            ".@.",
            "...",
        )
        val table = listOf(
            -5 to listOf(
                "...",
                ".@.",
                "...",
            ),
            0 to listOf(
                "...",
                ".@.",
                "...",
            ),
            4 to listOf(
                "...",
                ".@.",
                "...",
            ),
            5 to listOf(
                "111",
                "1@1",
                "111",
            ),
            9 to listOf(
                "111",
                "1@1",
                "111",
            ),
            10 to listOf(
                "111",
                "1@1",
                "111",
            ),
        )
        val expected = table.map { (_, spent) -> spent }

        // When
        val actual = table.map { (feet, _) -> aMoveOn(map, feet).spent() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover in the top left corner reaches the three squares the map has there`() {
        // Given
        val map = listOf(
            "@.",
            "..",
        )
        val expected = listOf(
            "@1",
            "11",
        )

        // When
        val actual = aMoveOn(map, feet = 5).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover in the bottom right corner reaches the three squares the map has there`() {
        // Given
        val map = listOf(
            "..",
            ".@",
        )
        val expected = listOf(
            "11",
            "1@",
        )

        // When
        val actual = aMoveOn(map, feet = 5).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover on a map of one square reaches nothing`() {
        // Given
        val map = listOf("@")
        val expected = listOf("@")

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each square further along costs 5 feet more`() {
        // Given
        val map = listOf("@....")
        val expected = listOf("@123.")

        // When
        val actual = aMoveOn(map, feet = 15).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the path to a square is every square walked through and the square itself`() {
        // Given
        val map = listOf("@....")
        val expected = listOf("@123.")

        // When
        val actual = aMoveOn(map, feet = 15).pathTo(Square(3, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover on the right edge walks left`() {
        // Given
        val map = listOf("....@")
        val expected = listOf("..21@")

        // When
        val actual = aMoveOn(map, feet = 10).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mover at the top walks down`() {
        // Given
        val map = listOf(
            "@",
            ".",
            ".",
            ".",
        )
        val expected = listOf(
            "@",
            "1",
            "2",
            ".",
        )

        // When
        val actual = aMoveOn(map, feet = 10).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walker goes round walls and brambles to every square 30 feet allows`() {
        // Given
        val map = listOf(
            "@....",
            ".###.",
            ".#~..",
            ".#.#.",
            "....o",
        )
        val expected = listOf(
            "@1234",
            "1###4",
            "2#~55",
            "3#5#6",
            "4456o",
        )

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `squares are found cheapest first and at the same cost in the order their paths were`() {
        // Given
        val map = listOf(
            "@....",
            ".###.",
            ".#~..",
            ".#.#.",
            "....o",
        )
        val expected = listOf(
            "@bdfi",
            "a###j",
            "c#~mn",
            "e#k#p",
            "ghloo",
        )

        // When
        val actual = aMoveOn(map, feet = 30).found()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the path to a far square turns where the walls let it`() {
        // Given
        val map = listOf(
            "@....",
            ".###.",
            ".#~..",
            ".#.#.",
            "....o",
        )
        val expected = listOf(
            "@123.",
            ".###4",
            ".#~5.",
            ".#.#6",
            "....o",
        )

        // When
        val actual = aMoveOn(map, feet = 30).pathTo(Square(4, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walker with 20 feet stops short of the squares 30 feet allows`() {
        // Given
        val map = listOf(
            "@....",
            ".###.",
            ".#~..",
            ".#.#.",
            "....o",
        )
        val expected = listOf(
            "@1234",
            "1###4",
            "2#~..",
            "3#.#.",
            "44..o",
        )

        // When
        val actual = aMoveOn(map, feet = 20).spent()

        // Then
        assertEquals(expected, actual)
    }
}
