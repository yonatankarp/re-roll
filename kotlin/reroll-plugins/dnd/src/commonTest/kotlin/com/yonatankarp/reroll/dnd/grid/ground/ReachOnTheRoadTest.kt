package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.aMoveOn
import com.yonatankarp.reroll.dnd.grid.marked
import kotlin.test.Test
import kotlin.test.assertEquals

// Moves on the roadside map of the shipped goblin ambush, where h is a boulder a walker crosses freely.
// A move is drawn on its map: @ the mover, # a wall, ~ difficult terrain, o another creature. What it reaches is drawn
// over the map as the 5-foot steps spent to end on each square: 1 for 5 feet, 2 for 10.
class ReachOnTheRoadTest {
    @Test
    fun `the fighter walks 30 feet from among its three companions`() {
        // Given
        val map = ROAD.marked('@', Square(2, 5)).marked('o', Square(2, 4), Square(3, 5), Square(2, 6))
        val expected = listOf(
            "####55####...###",
            "##444445##..h.##",
            "#3333345~~......",
            "222223456....h..",
            "21o123456.......",
            "21@o23456.......",
            "21o123456.......",
            "222223456..~~...",
            "#33333456.....##",
            "##4455456h...###",
            "####555####..###",
        )

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the path to a square past the brambles goes round them`() {
        // Given
        val map = ROAD.marked('@', Square(2, 5)).marked('o', Square(2, 4), Square(3, 5), Square(2, 6))
        val expected = listOf(
            "####..####...###",
            "##..h...##..h.##",
            "#.......~~......",
            ".h...........h..",
            "..o.............",
            "..@o..hh........",
            ".1o.............",
            "..2........~~...",
            "#..3..h.......##",
            "##..4~...h...###",
            "####...####..###",
        )

        // When
        val actual = aMoveOn(map, feet = 30).pathTo(Square(4, 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin walks 30 feet from beside the other two`() {
        // Given
        val map = ROAD.marked('@', Square(9, 4)).marked('o', Square(10, 5), Square(9, 6))
        val expected = listOf(
            "####54####444###",
            "##.65433##3334##",
            "#..6543233223456",
            ".h.6543211123456",
            "...654321@123456",
            "...6543211o23456",
            "...654322o223456",
            "..h6543333344456",
            "#..65444444455##",
            "##.6665555555###",
            "####.66####66###",
        )

        // When
        val actual = aMoveOn(map, feet = 30).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the path of a goblin to the far pines is the first found of those as short`() {
        // Given
        val map = ROAD.marked('@', Square(9, 4)).marked('o', Square(10, 5), Square(9, 6))
        val expected = listOf(
            "####..####...###",
            "##..h...##..h.##",
            "#.......~~......",
            ".h...........h..",
            ".........@......",
            "......hh1.o.....",
            ".......2.o......",
            "..h.....3..~~...",
            "#.....h..4....##",
            "##..~~...h5..###",
            "####...####6.###",
        )

        // When
        val actual = aMoveOn(map, feet = 30).pathTo(Square(11, 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard walks 15 feet out from behind the other three`() {
        // Given
        val map = ROAD.marked('@', Square(3, 5)).marked('o', Square(2, 4), Square(2, 5), Square(2, 6))
        val expected = listOf(
            "####..####...###",
            "##..h...##..h.##",
            "#333333.~~......",
            "3222223......h..",
            "32o1123.........",
            "32o@123h........",
            "32o1123.........",
            "3222223....~~...",
            "#333333.......##",
            "##..~~...h...###",
            "####...####..###",
        )

        // When
        val actual = aMoveOn(map, feet = 15).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walker beside the brambles pays 10 feet to enter them`() {
        // Given
        val map = ROAD.marked('@', Square(7, 2))
        val expected = listOf(
            "####32####...###",
            "##.43211##44h.##",
            "#..4321@2334....",
            ".h.432111234.h..",
            "...432222234....",
            "...433333334....",
            "...444444444....",
            "..h........~~...",
            "#.....h.......##",
            "##..~~...h...###",
            "####...####..###",
        )

        // When
        val actual = aMoveOn(map, feet = 20).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walker below the brambles goes round them where that is cheaper`() {
        // Given
        val map = ROAD.marked('@', Square(12, 8))
        val expected = listOf(
            "####..####...###",
            "##..h...##..h.##",
            "#.......~~......",
            ".h.......5555555",
            ".......555444444",
            "......h544433333",
            ".......543332223",
            "..h....543222123",
            "#.....h54321@1##",
            "##..~~.543211###",
            "####...####22###",
        )

        // When
        val actual = aMoveOn(map, feet = 25).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a squeezing mover leaves the corner of the pines`() {
        // Given
        val map = ROAD.marked('@', Square(1, 2))
        val expected = listOf(
            "####..####...###",
            "##12h...##..h.##",
            "#@12....~~......",
            "1112.........h..",
            "2222............",
            "......hh........",
            "................",
            "..h........~~...",
            "#.....h.......##",
            "##..~~...h...###",
            "####...####..###",
        )

        // When
        val actual = aMoveOn(map, feet = 10, squeeze = true).spent()

        // Then
        assertEquals(expected, actual)
    }
}
