package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.ROADSIDE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.actors
import com.yonatankarp.reroll.dnd.grid.battlemapOf
import com.yonatankarp.reroll.dnd.grid.byName
import com.yonatankarp.reroll.dnd.grid.drawn
import kotlin.test.Test
import kotlin.test.assertEquals

// A map is drawn with 1 to 9 on the party's start squares in order and a to i on the monsters'.
// The party is p1, p2 and so on, the monsters e1, e2 and so on.
class BattlemapPlaceTest {
    @Test
    fun `the party of four and the three goblins take their start squares on the road`() {
        // Given
        val drawn = ROADSIDE
        val expected = mapOf(
            "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
            "e1" to Square(9, 4), "e2" to Square(9, 6), "e3" to Square(10, 5),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 4), actors("e", 3)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lone hero and one goblin take the first start of each side`() {
        // Given
        val drawn = ROADSIDE
        val expected = mapOf(
            "p1" to Square(2, 4), "e1" to Square(9, 4),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 1), actors("e", 1)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fifth hero and a fourth goblin take the open squares nearest their sides last start`() {
        // Given
        val drawn = ROADSIDE
        val expected = mapOf(
            "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
            "p5" to Square(3, 4), "e1" to Square(9, 4), "e2" to Square(9, 6), "e3" to Square(10, 5),
            "e4" to Square(4, 1),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 5), actors("e", 4)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party of seven and six monsters fill the squares nearest their starts`() {
        // Given
        val drawn = ROADSIDE
        val expected = mapOf(
            "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
            "p5" to Square(3, 4), "p6" to Square(3, 6), "p7" to Square(4, 4), "e1" to Square(9, 4),
            "e2" to Square(9, 6), "e3" to Square(10, 5), "e4" to Square(4, 1), "e5" to Square(12, 1),
            "e6" to Square(1, 3),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 7), actors("e", 6)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `monsters are placed with no party`() {
        // Given
        val drawn = ROADSIDE
        val expected = mapOf(
            "e1" to Square(9, 4), "e2" to Square(9, 6),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 0), actors("e", 2)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party is placed with no monsters`() {
        // Given
        val drawn = ROADSIDE
        val expected = mapOf(
            "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 3), actors("e", 0)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second monster takes the square the party left open`() {
        // Given
        val drawn = listOf(
            "12",
            "a.",
        )
        val expected = mapOf(
            "p1" to Square(0, 0), "p2" to Square(1, 0), "e1" to Square(0, 1), "e2" to Square(1, 1),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 2), actors("e", 2)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster with no square left is not placed`() {
        // Given
        val drawn = listOf(
            "1a",
            "..",
        )
        val expected = mapOf(
            "p1" to Square(0, 0), "p2" to Square(0, 1), "p3" to Square(1, 0), "e1" to Square(1, 1),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 3), actors("e", 2)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nobody is placed in a wall`() {
        // Given
        val drawn = listOf(
            "1.#",
            "#.a",
        )
        val expected = mapOf(
            "p1" to Square(0, 0), "p2" to Square(1, 0), "e1" to Square(2, 1), "e2" to Square(1, 1),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 2), actors("e", 2)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party is placed in the order of its numbered starts and a monster too many is left out`() {
        // Given
        val drawn = listOf(
            "2.1",
            ".ab",
        )
        val expected = mapOf(
            "p1" to Square(2, 0), "p2" to Square(0, 0), "p3" to Square(0, 1), "p4" to Square(1, 0),
            "e1" to Square(1, 1), "e2" to Square(2, 1),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 4), actors("e", 3)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second monster stands beside the first`() {
        // Given
        val drawn = listOf(
            "1...",
            ".#..",
            "..a.",
        )
        val expected = mapOf(
            "p1" to Square(0, 0), "e1" to Square(2, 2), "e2" to Square(1, 2),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 1), actors("e", 2)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each side gathers round its own start`() {
        // Given
        val drawn = listOf(
            "1...",
            ".#..",
            "..a.",
        )
        val expected = mapOf(
            "p1" to Square(0, 0), "p2" to Square(0, 1), "p3" to Square(1, 0), "e1" to Square(2, 2),
            "e2" to Square(1, 2), "e3" to Square(2, 1),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 3), actors("e", 3)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fewer creatures than start squares take the first of them`() {
        // Given
        val drawn = listOf(
            "2.1",
            ".ab",
        )
        val expected = mapOf(
            "p1" to Square(2, 0), "p2" to Square(0, 0), "e1" to Square(1, 1),
        )

        // When
        val actual = battlemapOf(drawn).place(actors("p", 2), actors("e", 1)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what is done to the lists of starts it was built from later changes nothing`() {
        // Given
        val party = mutableListOf(Square(2, 0), Square(0, 0))
        val monsters = mutableListOf(Square(1, 1), Square(2, 1))
        val battlemap = battlemapOf(listOf("...", "..."), party, monsters)
        val expected = mapOf("p1" to Square(2, 0), "p2" to Square(0, 0), "e1" to Square(1, 1))

        // When
        party.clear()
        monsters.clear()
        val actual = battlemap.place(actors("p", 2), actors("e", 1)).positions.byName()

        // Then
        assertEquals(expected, actual)
    }
}
