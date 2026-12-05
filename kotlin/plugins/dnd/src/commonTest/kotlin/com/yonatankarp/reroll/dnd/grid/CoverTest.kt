package com.yonatankarp.reroll.dnd.grid

import com.yonatankarp.reroll.dnd.grid.Walls.Corner
import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d4b.ts (coverBonus, coverBetween), which printed the
// tables.
class CoverTest {
    private class Row(val rows: List<String>, val expected: List<String>, val openCorners: Set<Corner> = emptySet())

    @Test
    fun coverGoesFromNoneToTotalAndAddsToArmorClassUnlessItIsTotal() {
        // Given
        val expected = listOf("None" to 0, "Half" to 2, "ThreeQuarters" to 5, "Total" to 0)

        // When
        val actual = Cover.entries.map { it.name to it.acBonus }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun everySquareHasTheCoverTheTypeScriptGameGivesIt() {
        // Given: F is where the cover is counted from (G the same, standing in a wall), # a wall, h half cover,
        // t three-quarters cover, c a creature. Expected is every square's cover from there: 0 none, 2 half,
        // 5 three-quarters, T total.
        val table = listOf(
            Row(
                listOf("F...", "....", "...."),
                expected = listOf("0000", "0000", "0000"),
            ),
            Row(
                listOf("F#..", "....", "...."),
                expected = listOf("0022", "0000", "0000"),
            ),
            Row(
                listOf("F.#.", "....", "..#."),
                expected = listOf("0002", "0000", "0002"),
            ),
            Row(
                listOf(".....", "..#..", ".F...", "..#..", "....."),
                expected = listOf("00252", "00020", "00000", "00020", "00252"),
            ),
            Row(
                listOf("F#.", "#..", "..."),
                expected = listOf("002", "000", "200"),
            ),
            Row(
                listOf("F#.", "#..", "..."),
                expected = listOf("002", "000", "200"),
                openCorners = setOf(Corner(1, 1)),
            ),
            Row(
                listOf(".#F", "..#", "..."),
                expected = listOf("200", "000", "002"),
            ),
            Row(
                listOf(".#F", "..#", "..."),
                expected = listOf("200", "000", "002"),
                openCorners = setOf(Corner(2, 1)),
            ),
            Row(
                listOf("...", "#..", "F#."),
                expected = listOf("200", "000", "002"),
            ),
            Row(
                listOf("...", "#..", "F#."),
                expected = listOf("200", "000", "002"),
                openCorners = setOf(Corner(1, 2)),
            ),
            Row(
                listOf("...", "..#", ".#F"),
                expected = listOf("002", "000", "200"),
                openCorners = setOf(Corner(2, 2)),
            ),
            Row(
                listOf("...", "..#", ".#F"),
                expected = listOf("002", "000", "200"),
            ),
            Row(
                listOf("F..#....", "..#.....", ".#......", "#......."),
                expected = listOf("00002222", "00022222", "005TTTTT", "02TTTTTT"),
            ),
            Row(
                listOf("F..#....", "..#.....", ".#......", "#......."),
                expected = listOf("00002222", "00022222", "00255555", "02525555"),
                openCorners = setOf(Corner(3, 1), Corner(2, 2), Corner(1, 3)),
            ),
            Row(
                listOf("F..#....", "..#.....", ".#......", "#......."),
                expected = listOf("00002222", "00022222", "00255TTT", "0252555T"),
                openCorners = setOf(Corner(2, 2)),
            ),
            Row(
                listOf("F.h..", ".....", "..h..", "....."),
                expected = listOf("00022", "00002", "00020", "00222"),
            ),
            Row(
                listOf("F.t..", ".....", "..t..", "....."),
                expected = listOf("00055", "00005", "00050", "00555"),
            ),
            Row(
                listOf("F.c..", ".....", "..c..", "....."),
                expected = listOf("00022", "00002", "00020", "00222"),
            ),
            Row(
                listOf("F.ht.", ".t.h.", "..c..", "h...."),
                expected = listOf("00025", "00502", "05555", "00555"),
            ),
            Row(
                listOf("F#h..", ".t#..", "..c#.", "....."),
                expected = listOf("00222", "00522", "0555T", "00555"),
            ),
            Row(
                listOf("..........", "....##....", "....##....", "F........."),
                expected = listOf("0000225TTT", "00002TTTTT", "0000022222", "0000000000"),
            ),
            Row(
                listOf("...#......", "...#......", "F..#......", "...#......"),
                expected = listOf("0002TTTTTT", "0002TTTTTT", "0000TTTTTT", "0002TTTTTT"),
            ),
            Row(
                listOf("....", ".##.", ".##.", "F..."),
                expected = listOf("02TT", "02TT", "0022", "0000"),
            ),
            Row(
                listOf(".....", "#####", "..F..", "....."),
                expected = listOf("TTTTT", "22022", "00000", "00000"),
            ),
            Row(
                listOf("..#..", "..#..", "F.#..", ".....", "....."),
                expected = listOf("002TT", "002TT", "00022", "00000", "00000"),
            ),
            Row(
                listOf("G..", "...", "..."),
                expected = listOf("000", "000", "000"),
            ),
            Row(
                listOf("G#.", "...", "..."),
                expected = listOf("002", "000", "000"),
            ),
            Row(
                listOf("F#", "##"),
                expected = listOf("00", "02"),
            ),
            Row(
                listOf("F##", ".##", "..."),
                expected = listOf("002", "02T", "025"),
            ),
            Row(
                listOf("#F#", "...", "#.#"),
                expected = listOf("000", "000", "000"),
            ),
            Row(
                listOf("..F..", ".#.#.", ".....", ".#.#.", "....."),
                expected = listOf("00000", "20002", "52025", "20002", "52025"),
            ),
            Row(
                listOf("F.....", "..##..", "......", ".#..#.", "......"),
                expected = listOf("000000", "000222", "00225T", "00202T", "022025"),
            ),
            Row(
                listOf("F..", ".#.", "..#", "#.."),
                expected = listOf("000", "002", "025", "022"),
            ),
            Row(
                listOf("F.#.", "..#.", "#...", "...."),
                expected = listOf("0002", "002T", "0022", "2000"),
            ),
            Row(
                listOf("....F", "...#.", "..#..", ".#...", "....."),
                expected = listOf("00000", "00200", "02520", "25200", "52000"),
            ),
            Row(
                listOf("...#..#", ".F.....", "....#.#", "....#.#", "..##...", ".##.#.#"),
                expected = listOf("0000220", "0000000", "0000022", "00002TT", "00025TT", "005TTTT"),
            ),
            Row(
                ROAD.marked('F', Square(2, 5)),
                expected = listOf(
                    "T50222025TT5225T", "5200000002220202", "2200000000000002", "0000000000000022", "0000000000222222",
                    "0000000222222222", "0000000000222222", "0000000000000000", "0020000200000002", "522200022220005T",
                    "T5222000222222TT",
                ),
            ),
            Row(
                ROAD.marked('F', Square(9, 4)),
                expected = listOf(
                    "T5220222T200225T", "5002000220000202", "0000000000000022", "2000000000000022", "0000000000000000",
                    "0002222000000000", "2222222000000000", "2222220000000000", "2222200000000002", "522202200000005T",
                    "T5202222222202TT",
                ),
            ),
            Row(
                ROAD.marked('F', Square(4, 0)),
                expected = listOf(
                    "2220000222222222", "T20000002TTTTTTT", "2202220022225TTT", "2022222000002222", "2222222200000022",
                    "2222222220000000", "2222222222000000", "2222222222200000", "2222222222220002", "522222222222205T",
                    "T5222222222222TT",
                ),
            ),
            Row(
                ROAD.marked('c', Square(9, 4), Square(5, 5)).marked('F', Square(10, 5)),
                expected = listOf(
                    "T5222222T200225T", "5222222220000002", "0022222220000022", "2000022222000020", "2222200020000000",
                    "2222222000000000", "2222200000000000", "2200000000000000", "2000020000000002", "500222000000005T",
                    "T5222022220002TT",
                ),
            ),
            Row(
                ROAD.marked('F', Square(13, 9)),
                expected = listOf(
                    "T5220225T200225T", "5222000220000202", "2222200000000200", "2222220000000000", "0002222000000000",
                    "0000022000000000", "2000000000000002", "2222200000000025", "222222000000002T", "522222222000000T",
                    "T52222222200002T",
                ),
            ),
            Row(
                ROAD.marked('F', Square(7, 2)),
                expected = listOf(
                    "T52202205TT5225T", "5222000002220222", "0000000000000000", "2000000000000022", "0000000000000002",
                    "0000000000000000", "0000022200000000", "0200022200000000", "2220222220000002", "520222222000005T",
                    "T5222222222202TT",
                ),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            val terrain = terrainOf(row.rows, walls = "#G", openCorners = row.openCorners)
            val from = squaresOf(row.rows, "FG").single()
            val creatures = squaresOf(row.rows, "c").toSet()
            drawn(gridOf(row.rows)) { square -> terrain.cover(from, square, creatures).code() }
        }

        // Then
        assertEquals(expected, actual)
    }
}
