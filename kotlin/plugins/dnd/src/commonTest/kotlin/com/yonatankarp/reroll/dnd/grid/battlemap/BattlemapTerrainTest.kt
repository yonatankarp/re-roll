package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemapOf
import com.yonatankarp.reroll.dnd.grid.coverFrom
import com.yonatankarp.reroll.dnd.grid.walkedFrom
import kotlin.test.Test
import kotlin.test.assertEquals

// A map's codes become its walls, difficult terrain and cover, and the rest is open ground. From the party's first
// start square, a test draws every square's cover (0 none, 2 half, 5 three-quarters, T total), or draws over the
// written map where a walker gets in 30 feet: @ the walker, and on each square reached the 5-foot steps spent.
class BattlemapTerrainTest {
    @Test
    fun `the roadside map gives the cover its pines and boulders allow`() {
        // Given
        val written = ROAD
        val party = listOf(Square(2, 4), Square(2, 5), Square(2, 6), Square(3, 5))
        val monsters = listOf(Square(9, 4), Square(9, 6), Square(10, 5))
        val expected = listOf(
            "T50222025TTT525T",
            "5000000002222222",
            "2200000000000000",
            "2000000000000022",
            "0000000000000000",
            "0000000222222000",
            "0000000222222222",
            "0000000000222222",
            "0020000200002222",
            "502000222020005T",
            "T5222002222222TT",
        )

        // When
        val actual = battlemapOf(written, party, monsters).terrain.coverFrom(party.first())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walker on the roadside map is stopped by pines and slowed by brambles`() {
        // Given
        val written = ROAD
        val party = listOf(Square(2, 4), Square(2, 5), Square(2, 6), Square(3, 5))
        val monsters = listOf(Square(9, 4), Square(9, 6), Square(10, 5))
        val expected = listOf(
            "####44####...###",
            "##333345##..h.##",
            "#2222345~~......",
            "211123456....h..",
            "21@123456.......",
            "211123456.......",
            "222223456.......",
            "333333456..~~...",
            "#44444456.....##",
            "##5566556h...###",
            "####666####..###",
        )

        // When
        val actual = battlemapOf(written, party, monsters).terrain.walkedFrom(party.first(), feet = 30, written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cover codes give their own cover on a map of every code`() {
        // Given
        val written = listOf(
            "..t.~.",
            ".h#~..",
            "dxw...",
            ".#t.h.",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(5, 3))
        val expected = listOf(
            "000555",
            "002255",
            "022252",
            "002222",
        )

        // When
        val actual = battlemapOf(written, party, monsters).terrain.coverFrom(party.first())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall blocks and rough ground slows a walker on a map of every code`() {
        // Given
        val written = listOf(
            "..t.~.",
            ".h#~..",
            "dxw...",
            ".#t.h.",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(5, 3))
        val expected = listOf(
            "@12355",
            "11#445",
            "222345",
            "3#3345",
        )

        // When
        val actual = battlemapOf(written, party, monsters).terrain.walkedFrom(party.first(), feet = 30, written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dim light darkness and the code w give no cover of their own`() {
        // Given
        val written = listOf(
            "dd~~xx",
            "wwhhtt",
            "..##..",
            "~h.t.w",
        )
        val party = listOf(Square(0, 3), Square(1, 0))
        val monsters = listOf(Square(5, 0))
        val expected = listOf(
            "002225",
            "00225T",
            "002222",
            "002255",
        )

        // When
        val actual = battlemapOf(written, party, monsters).terrain.coverFrom(party.first())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dim light darkness and the code w are open ground to walk across`() {
        // Given
        val written = listOf(
            "dd~~xx",
            "wwhhtt",
            "..##..",
            "~h.t.w",
        )
        val party = listOf(Square(0, 3), Square(1, 0))
        val monsters = listOf(Square(5, 0))
        val expected = listOf(
            "334445",
            "222345",
            "11##45",
            "@12345",
        )

        // When
        val actual = battlemapOf(written, party, monsters).terrain.walkedFrom(party.first(), feet = 30, written)

        // Then
        assertEquals(expected, actual)
    }
}
