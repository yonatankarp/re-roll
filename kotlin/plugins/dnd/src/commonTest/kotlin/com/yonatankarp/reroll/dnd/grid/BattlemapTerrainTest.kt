package com.yonatankarp.reroll.dnd.grid

import kotlin.test.Test
import kotlin.test.assertEquals

// A map's codes become its walls, difficult terrain and cover, and the rest is open ground. Each test reads, from
// the party's first start square, every square's cover (0 none, 2 half, 5 three-quarters, T total) and where a
// walker gets in 30 feet, each reach as "square/feet/path".
class BattlemapTerrainTest {
    @Test
    fun `the roadside map gives the cover and the walk its pines brambles and boulders allow`() {
        // Given
        val written = ROAD
        val party = listOf(Square(2, 4), Square(2, 5), Square(2, 6), Square(3, 5))
        val monsters = listOf(Square(9, 4), Square(9, 6), Square(10, 5))
        val cover = listOf(
            "T50222025TTT525T", "5000000002222222", "2200000000000000", "2000000000000022", "0000000000000000",
            "0000000222222000", "0000000222222222", "0000000000222222", "0020000200002222", "502000222020005T",
            "T5222002222222TT",
        )
        val reach = listOf(
            "1,3/5/1,3", "1,4/5/1,4", "1,5/5/1,5", "2,3/5/2,3", "2,5/5/2,5", "3,3/5/3,3", "3,4/5/3,4",
            "3,5/5/3,5", "0,3/10/1,3>0,3", "0,4/10/1,3>0,4", "1,2/10/1,3>1,2", "2,2/10/1,3>2,2",
            "0,5/10/1,4>0,5", "0,6/10/1,5>0,6", "1,6/10/1,5>1,6", "2,6/10/1,5>2,6", "3,2/10/2,3>3,2",
            "3,6/10/2,5>3,6", "4,2/10/3,3>4,2", "4,3/10/3,3>4,3", "4,4/10/3,3>4,4", "4,5/10/3,4>4,5",
            "4,6/10/3,5>4,6", "2,1/15/1,3>1,2>2,1", "3,1/15/1,3>2,2>3,1", "0,7/15/1,5>0,6>0,7",
            "1,7/15/1,5>0,6>1,7", "2,7/15/1,5>1,6>2,7", "3,7/15/1,5>2,6>3,7", "4,1/15/2,3>3,2>4,1",
            "4,7/15/2,5>3,6>4,7", "5,1/15/3,3>4,2>5,1", "5,2/15/3,3>4,2>5,2", "5,3/15/3,3>4,2>5,3",
            "5,4/15/3,3>4,3>5,4", "5,5/15/3,3>4,4>5,5", "5,6/15/3,4>4,5>5,6", "5,7/15/3,5>4,6>5,7",
            "4,0/20/1,3>2,2>3,1>4,0", "1,8/20/1,5>0,6>0,7>1,8", "2,8/20/1,5>0,6>1,7>2,8",
            "3,8/20/1,5>1,6>2,7>3,8", "4,8/20/1,5>2,6>3,7>4,8", "5,0/20/2,3>3,2>4,1>5,0",
            "5,8/20/2,5>3,6>4,7>5,8", "6,1/20/3,3>4,2>5,1>6,1", "6,2/20/3,3>4,2>5,1>6,2",
            "6,3/20/3,3>4,2>5,2>6,3", "6,4/20/3,3>4,2>5,3>6,4", "6,5/20/3,3>4,3>5,4>6,5",
            "6,6/20/3,3>4,4>5,5>6,6", "6,7/20/3,4>4,5>5,6>6,7", "6,8/20/3,5>4,6>5,7>6,8",
            "2,9/25/1,5>0,6>0,7>1,8>2,9", "3,9/25/1,5>0,6>1,7>2,8>3,9", "4,9/30/1,5>1,6>2,7>3,8>4,9",
            "5,9/30/1,5>2,6>3,7>4,8>5,9", "6,9/25/2,5>3,6>4,7>5,8>6,9", "7,1/25/3,3>4,2>5,1>6,1>7,1",
            "7,2/25/3,3>4,2>5,1>6,1>7,2", "7,3/25/3,3>4,2>5,1>6,2>7,3", "7,4/25/3,3>4,2>5,2>6,3>7,4",
            "7,5/25/3,3>4,2>5,3>6,4>7,5", "7,6/25/3,3>4,3>5,4>6,5>7,6", "7,7/25/3,3>4,4>5,5>6,6>7,7",
            "7,8/25/3,4>4,5>5,6>6,7>7,8", "7,9/25/3,5>4,6>5,7>6,8>7,9", "4,10/30/1,5>0,6>1,7>2,8>3,9>4,10",
            "5,10/30/2,5>3,6>4,7>5,8>6,9>5,10", "6,10/30/2,5>3,6>4,7>5,8>6,9>6,10",
            "8,3/30/3,3>4,2>5,1>6,1>7,2>8,3", "8,4/30/3,3>4,2>5,1>6,2>7,3>8,4",
            "8,5/30/3,3>4,2>5,2>6,3>7,4>8,5", "8,6/30/3,3>4,2>5,3>6,4>7,5>8,6",
            "8,7/30/3,3>4,3>5,4>6,5>7,6>8,7", "8,8/30/3,3>4,4>5,5>6,6>7,7>8,8",
            "8,9/30/3,4>4,5>5,6>6,7>7,8>8,9",
        )
        val expected = cover to reach

        // When
        val terrain = battlemapOf(written, party, monsters).terrain
        val from = party.first()
        val walls = squaresOf(written, "#").toSet()
        val actual = drawn(terrain.grid) { square -> terrain.cover(from, square, emptySet()).code() } to
            terrain.reachable(from, 30, blocked = walls, occupied = emptySet(), squeeze = false).map { it.text() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall blocks rough ground slows and cover is counted on a map of every code`() {
        // Given
        val written = listOf(
            "..t.~.",
            ".h#~..",
            "dxw...",
            ".#t.h.",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(5, 3))
        val cover = listOf("000555", "002255", "022252", "002222")
        val reach = listOf(
            "0,1/5/0,1", "1,0/5/1,0", "1,1/5/1,1", "0,2/10/0,1>0,2", "1,2/10/0,1>1,2", "2,0/10/1,0>2,0",
            "2,2/10/1,1>2,2", "0,3/15/0,1>0,2>0,3", "2,3/15/0,1>1,2>2,3", "3,0/15/1,0>2,0>3,0",
            "3,1/20/1,0>2,0>3,1", "3,2/15/1,1>2,2>3,2", "3,3/15/1,1>2,2>3,3", "4,0/25/1,0>2,0>3,0>4,0",
            "4,1/20/1,0>2,0>3,0>4,1", "4,2/20/1,1>2,2>3,2>4,2", "4,3/20/1,1>2,2>3,2>4,3",
            "5,0/25/1,0>2,0>3,0>4,1>5,0", "5,1/25/1,0>2,0>3,0>4,1>5,1", "5,2/25/1,0>2,0>3,0>4,1>5,2",
            "5,3/25/1,1>2,2>3,2>4,2>5,3",
        )
        val expected = cover to reach

        // When
        val terrain = battlemapOf(written, party, monsters).terrain
        val from = party.first()
        val walls = squaresOf(written, "#").toSet()
        val actual = drawn(terrain.grid) { square -> terrain.cover(from, square, emptySet()).code() } to
            terrain.reachable(from, 30, blocked = walls, occupied = emptySet(), squeeze = false).map { it.text() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dim light darkness and the code w are open ground to walk and see across`() {
        // Given
        val written = listOf(
            "dd~~xx",
            "wwhhtt",
            "..##..",
            "~h.t.w",
        )
        val party = listOf(Square(0, 3), Square(1, 0))
        val monsters = listOf(Square(5, 0))
        val cover = listOf("002225", "00225T", "002222", "002255")
        val reach = listOf(
            "0,2/5/0,2", "1,2/5/1,2", "1,3/5/1,3", "0,1/10/0,2>0,1", "1,1/10/0,2>1,1", "2,1/10/1,2>2,1",
            "2,3/10/1,2>2,3", "0,0/15/0,2>0,1>0,0", "1,0/15/0,2>0,1>1,0", "2,0/20/0,2>1,1>2,0",
            "3,0/20/1,2>2,1>3,0", "3,1/15/1,2>2,1>3,1", "3,3/15/1,2>2,3>3,3", "4,0/20/1,2>2,1>3,1>4,0",
            "4,1/20/1,2>2,1>3,1>4,1", "4,2/20/1,2>2,1>3,1>4,2", "4,3/20/1,2>2,3>3,3>4,3",
            "5,0/25/1,2>2,1>3,1>4,0>5,0", "5,1/25/1,2>2,1>3,1>4,0>5,1", "5,2/25/1,2>2,1>3,1>4,1>5,2",
            "5,3/25/1,2>2,1>3,1>4,2>5,3",
        )
        val expected = cover to reach

        // When
        val terrain = battlemapOf(written, party, monsters).terrain
        val from = party.first()
        val walls = squaresOf(written, "#").toSet()
        val actual = drawn(terrain.grid) { square -> terrain.cover(from, square, emptySet()).code() } to
            terrain.reachable(from, 30, blocked = walls, occupied = emptySet(), squeeze = false).map { it.text() }

        // Then
        assertEquals(expected, actual)
    }
}
