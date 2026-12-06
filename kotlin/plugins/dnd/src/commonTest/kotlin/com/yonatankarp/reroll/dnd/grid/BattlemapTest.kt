package com.yonatankarp.reroll.dnd.grid

import com.yonatankarp.reroll.dnd.grid.Battlemap.Finding
import com.yonatankarp.reroll.dnd.grid.Battlemap.Finding.ColumnsOutOfRange
import com.yonatankarp.reroll.dnd.grid.Battlemap.Finding.MonstersOutOfReach
import com.yonatankarp.reroll.dnd.grid.Battlemap.Finding.NoStarts
import com.yonatankarp.reroll.dnd.grid.Battlemap.Finding.RowsOutOfRange
import com.yonatankarp.reroll.dnd.grid.Battlemap.Finding.StartNotOpen
import com.yonatankarp.reroll.dnd.grid.Battlemap.Finding.UnknownCode
import com.yonatankarp.reroll.dnd.grid.Battlemap.Finding.WrongRowCount
import com.yonatankarp.reroll.dnd.grid.Battlemap.Finding.WrongRowLength
import com.yonatankarp.reroll.dnd.grid.Battlemap.Side
import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d4b.ts (BattlemapSchema's issues;
// placeOnMap as combat/start.ts calls it; coverBetween and reachableSquares over the sets terrainOf and wallKeys take
// from a map).
class BattlemapTest {
    private class Row(
        val columns: Int,
        val rows: Int,
        val codes: List<String>,
        val party: List<Square>,
        val monsters: List<Square>,
        val expected: List<Finding>,
    )

    private class Placed(val rows: List<String>, val party: Int, val monsters: Int, val expected: Map<String, Square>)

    private class Read(
        val codes: List<String>,
        val party: List<Square>,
        val monsters: List<Square>,
        val expectedCover: List<String>,
        val expectedReach: List<String>,
    )

    @Test
    fun aMapIsReadOrEverythingWrongWithItIsFoundInTheOrderTheTypeScriptGameReportsIt() {
        // Given
        val table = listOf(
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = emptyList(),
            ),
            Row(
                columns = 16, rows = 11,
                codes = ROAD,
                party = listOf(Square(2, 4), Square(2, 5), Square(2, 6), Square(3, 5)),
                monsters = listOf(Square(9, 4), Square(9, 6), Square(10, 5)),
                expected = emptyList(),
            ),
            Row(
                columns = 2, rows = 2,
                codes = listOf("..", ".."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(1, 1)),
                expected = emptyList(),
            ),
            Row(
                columns = 60, rows = 2,
                codes = listOf(".".repeat(60), ".".repeat(60)),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(59, 1)),
                expected = emptyList(),
            ),
            Row(
                columns = 2, rows = 60,
                codes = List(60) { ".." },
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(1, 59)),
                expected = emptyList(),
            ),
            Row(
                columns = 1, rows = 2,
                codes = listOf(".", "."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(0, 1)),
                expected = listOf(ColumnsOutOfRange(1)),
            ),
            Row(
                columns = 2, rows = 1,
                codes = listOf(".."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(1, 0)),
                expected = listOf(RowsOutOfRange(1)),
            ),
            Row(
                columns = 61, rows = 2,
                codes = listOf(".".repeat(61), ".".repeat(61)),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(1, 1)),
                expected = listOf(ColumnsOutOfRange(61)),
            ),
            Row(
                columns = 2, rows = 61,
                codes = List(61) { ".." },
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(1, 1)),
                expected = listOf(RowsOutOfRange(61)),
            ),
            Row(
                columns = 1, rows = 61,
                codes = List(61) { "." },
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(0, 1)),
                expected = listOf(ColumnsOutOfRange(1), RowsOutOfRange(61)),
            ),
            Row(
                columns = 0, rows = 0,
                codes = emptyList(),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(0, 0)),
                expected = listOf(
                    ColumnsOutOfRange(0), RowsOutOfRange(0), StartNotOpen(Side.Party, Square(0, 0)),
                    StartNotOpen(Side.Monsters, Square(0, 0)),
                ),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = emptyList(),
                monsters = listOf(Square(2, 1)),
                expected = listOf(NoStarts(Side.Party)),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = listOf(Square(0, 0)),
                monsters = emptyList(),
                expected = listOf(NoStarts(Side.Monsters), MonstersOutOfReach),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = emptyList(),
                monsters = emptyList(),
                expected = listOf(NoStarts(Side.Party), NoStarts(Side.Monsters)),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("..?", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(UnknownCode(row = 0)),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("A..", ".b.", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(UnknownCode(row = 0), UnknownCode(row = 1), WrongRowCount(written = 3, rows = 2)),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("#.~", "htd"),
                party = listOf(Square(1, 0)),
                monsters = listOf(Square(2, 1)),
                expected = emptyList(),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("xw.", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = emptyList(),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf(".. ", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(UnknownCode(row = 0)),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("..H", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(UnknownCode(row = 0)),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 0)),
                expected = listOf(WrongRowCount(written = 1, rows = 2)),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "...", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(WrongRowCount(written = 3, rows = 2)),
            ),
            Row(
                columns = 3, rows = 3,
                codes = listOf("...", "..", "...."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 2)),
                expected = listOf(
                    WrongRowLength(row = 1, written = 2, columns = 3),
                    WrongRowLength(row = 2, written = 4, columns = 3),
                ),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("..", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(WrongRowLength(row = 0, written = 2, columns = 3)),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "...."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(WrongRowLength(row = 1, written = 4, columns = 3)),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("", ""),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(
                    WrongRowLength(row = 0, written = 0, columns = 3),
                    WrongRowLength(row = 1, written = 0, columns = 3),
                ),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("#..", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(StartNotOpen(Side.Party, Square(0, 0))),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..#"),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(StartNotOpen(Side.Monsters, Square(2, 1))),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = listOf(Square(3, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(StartNotOpen(Side.Party, Square(3, 0))),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = listOf(Square(0, 2)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(StartNotOpen(Side.Party, Square(0, 2))),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 2)),
                expected = listOf(StartNotOpen(Side.Monsters, Square(2, 2))),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = listOf(Square(0, 0), Square(5, 5), Square(1, 1)),
                monsters = listOf(Square(9, 9), Square(2, 1)),
                expected = listOf(StartNotOpen(Side.Party, Square(5, 5)), StartNotOpen(Side.Monsters, Square(9, 9))),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("#.#", "..."),
                party = listOf(Square(0, 0), Square(2, 0)),
                monsters = listOf(Square(0, 0), Square(1, 0)),
                expected = listOf(
                    StartNotOpen(Side.Party, Square(0, 0)), StartNotOpen(Side.Party, Square(2, 0)),
                    StartNotOpen(Side.Monsters, Square(0, 0)),
                ),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf(".#.", ".#."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(MonstersOutOfReach),
            ),
            Row(
                columns = 3, rows = 3,
                codes = listOf(".#.", "#..", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 2)),
                expected = emptyList(),
            ),
            Row(
                columns = 4, rows = 2,
                codes = listOf(".#..", ".#.."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(MonstersOutOfReach),
            ),
            Row(
                columns = 4, rows = 2,
                codes = listOf(".#..", ".#.."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(3, 1)),
                expected = listOf(MonstersOutOfReach),
            ),
            Row(
                columns = 4, rows = 2,
                codes = listOf(".#..", ".#.."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(3, 1), Square(0, 1)),
                expected = emptyList(),
            ),
            Row(
                columns = 4, rows = 2,
                codes = listOf(".#..", ".#.."),
                party = listOf(Square(3, 0), Square(0, 0)),
                monsters = listOf(Square(0, 1)),
                expected = listOf(MonstersOutOfReach),
            ),
            Row(
                columns = 4, rows = 2,
                codes = listOf(".#..", ".#.."),
                party = listOf(Square(0, 0), Square(3, 0)),
                monsters = listOf(Square(3, 1)),
                expected = listOf(MonstersOutOfReach),
            ),
            Row(
                columns = 3, rows = 3,
                codes = listOf("..#", ".#.", "#.."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 2)),
                expected = emptyList(),
            ),
            Row(
                columns = 5, rows = 3,
                codes = listOf(".#...", ".#.#.", "...#."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(4, 0)),
                expected = emptyList(),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf(".~.", "htd"),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 0)),
                expected = emptyList(),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(0, 0)),
                expected = emptyList(),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = listOf(Square(1, 1), Square(1, 1)),
                monsters = listOf(Square(2, 1)),
                expected = emptyList(),
            ),
            Row(
                columns = 4, rows = 2,
                codes = listOf("..?.", "..."),
                party = emptyList(),
                monsters = listOf(Square(9, 9)),
                expected = listOf(
                    UnknownCode(row = 0), NoStarts(Side.Party), WrongRowLength(row = 1, written = 3, columns = 4),
                    StartNotOpen(Side.Monsters, Square(9, 9)),
                ),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("#..", "..."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(1, 0)),
                expected = listOf(StartNotOpen(Side.Party, Square(0, 0))),
            ),
            Row(
                columns = 4, rows = 3,
                codes = listOf(".#..", "##..", "...."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(3, 2)),
                expected = listOf(MonstersOutOfReach),
            ),
            Row(
                columns = 4, rows = 3,
                codes = listOf(".#..", "##..", "...."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(MonstersOutOfReach),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = listOf(Square(5, 5)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(StartNotOpen(Side.Party, Square(5, 5))),
            ),
            Row(
                columns = 3, rows = 2,
                codes = listOf("...", "..."),
                party = listOf(Square(5, 5), Square(0, 0)),
                monsters = listOf(Square(2, 1)),
                expected = listOf(StartNotOpen(Side.Party, Square(5, 5))),
            ),
            Row(
                columns = 4, rows = 3,
                codes = listOf("#...", "....", "...."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(3, 2)),
                expected = listOf(StartNotOpen(Side.Party, Square(0, 0))),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            when (val result = Battlemap.of(row.columns, row.rows, row.codes, row.party, row.monsters)) {
                is Battlemap.Result.Built -> emptyList()
                is Battlemap.Result.Refused -> result.findings
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    // A deliberate difference: the TypeScript game walks a map of the wrong size too, and for the second and third
    // maps here reports that the party can't walk to any monster's start as well.
    @Test
    fun aMapOfTheWrongSizeIsRefusedWithoutBeingWalked() {
        // Given
        val table = listOf(
            Row(
                columns = 30_000, rows = 30_000,
                codes = emptyList(),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(1, 1)),
                expected = listOf(
                    ColumnsOutOfRange(30_000), RowsOutOfRange(30_000), WrongRowCount(written = 0, rows = 30_000),
                ),
            ),
            Row(
                columns = 61, rows = 2,
                codes = List(2) { ".#" + ".".repeat(59) },
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(60, 1)),
                expected = listOf(ColumnsOutOfRange(61)),
            ),
            Row(
                columns = 2, rows = 61,
                codes = listOf("..", "##") + List(59) { ".." },
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(1, 60)),
                expected = listOf(RowsOutOfRange(61)),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            when (val result = Battlemap.of(row.columns, row.rows, row.codes, row.party, row.monsters)) {
                is Battlemap.Result.Built -> emptyList()
                is Battlemap.Result.Refused -> result.findings
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    // Two party members and one monster on "2.1/.ab": the placing table's row for that map. With either list of
    // starts emptied, its creatures would be put by the top left corner instead.
    @Test
    fun whatIsDoneToTheListsOfStartsItWasBuiltFromLaterChangesNothing() {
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

    @Test
    fun thePartyThenTheMonstersArePlacedOnTheirStartSquares() {
        // Given: 1 to 9 are the party's start squares in order, a to i the monsters'; so many of each are placed
        val table = listOf(
            Placed(
                ROADSIDE,
                party = 4, monsters = 3,
                expected = mapOf(
                    "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
                    "e1" to Square(9, 4), "e2" to Square(9, 6), "e3" to Square(10, 5),
                ),
            ),
            Placed(
                ROADSIDE,
                party = 1, monsters = 1,
                expected = mapOf("p1" to Square(2, 4), "e1" to Square(9, 4)),
            ),
            Placed(
                ROADSIDE,
                party = 5, monsters = 4,
                expected = mapOf(
                    "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
                    "p5" to Square(3, 4), "e1" to Square(9, 4), "e2" to Square(9, 6), "e3" to Square(10, 5),
                    "e4" to Square(4, 1),
                ),
            ),
            Placed(
                ROADSIDE,
                party = 7, monsters = 6,
                expected = mapOf(
                    "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
                    "p5" to Square(3, 4), "p6" to Square(3, 6), "p7" to Square(4, 4), "e1" to Square(9, 4),
                    "e2" to Square(9, 6), "e3" to Square(10, 5), "e4" to Square(4, 1), "e5" to Square(12, 1),
                    "e6" to Square(1, 3),
                ),
            ),
            Placed(
                ROADSIDE,
                party = 0, monsters = 2,
                expected = mapOf("e1" to Square(9, 4), "e2" to Square(9, 6)),
            ),
            Placed(
                ROADSIDE,
                party = 3, monsters = 0,
                expected = mapOf("p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6)),
            ),
            Placed(
                listOf("12", "a."),
                party = 2, monsters = 2,
                expected = mapOf(
                    "p1" to Square(0, 0), "p2" to Square(1, 0), "e1" to Square(0, 1), "e2" to Square(1, 1),
                ),
            ),
            Placed(
                listOf("1a", ".."),
                party = 3, monsters = 2,
                expected = mapOf(
                    "p1" to Square(0, 0), "p2" to Square(0, 1), "p3" to Square(1, 0), "e1" to Square(1, 1),
                ),
            ),
            Placed(
                listOf("1.#", "#.a"),
                party = 2, monsters = 2,
                expected = mapOf(
                    "p1" to Square(0, 0), "p2" to Square(1, 0), "e1" to Square(2, 1), "e2" to Square(1, 1),
                ),
            ),
            Placed(
                listOf("2.1", ".ab"),
                party = 4, monsters = 3,
                expected = mapOf(
                    "p1" to Square(2, 0), "p2" to Square(0, 0), "p3" to Square(0, 1), "p4" to Square(1, 0),
                    "e1" to Square(1, 1), "e2" to Square(2, 1),
                ),
            ),
            Placed(
                listOf("1...", ".#..", "..a."),
                party = 1, monsters = 2,
                expected = mapOf("p1" to Square(0, 0), "e1" to Square(2, 2), "e2" to Square(1, 2)),
            ),
            Placed(
                listOf("1...", ".#..", "..a."),
                party = 3, monsters = 3,
                expected = mapOf(
                    "p1" to Square(0, 0), "p2" to Square(0, 1), "p3" to Square(1, 0), "e1" to Square(2, 2),
                    "e2" to Square(1, 2), "e3" to Square(2, 1),
                ),
            ),
            Placed(
                listOf("2.1", ".ab"),
                party = 2, monsters = 1,
                expected = mapOf("p1" to Square(2, 0), "p2" to Square(0, 0), "e1" to Square(1, 1)),
            ),
        )
        val expected = table.map { gridOf(it.rows) to it.expected }

        // When
        val actual = table.map { row ->
            val placement = battlemapOf(row.rows).place(actors("p", row.party), actors("e", row.monsters))
            placement.grid to placement.positions.byName()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aMapsCodesBecomeItsWallsDifficultTerrainAndCoverAndTheRestIsOpenGround() {
        // Given: for the party's first start square, every square's cover from it (0 none, 2 half, 5 three-quarters,
        // T total) and where it can walk in 30 feet, each reach as "square/feet/path"
        val table = listOf(
            Read(
                ROAD,
                party = listOf(Square(2, 4), Square(2, 5), Square(2, 6), Square(3, 5)),
                monsters = listOf(Square(9, 4), Square(9, 6), Square(10, 5)),
                expectedCover = listOf(
                    "T50222025TTT525T", "5000000002222222", "2200000000000000", "2000000000000022", "0000000000000000",
                    "0000000222222000", "0000000222222222", "0000000000222222", "0020000200002222", "502000222020005T",
                    "T5222002222222TT",
                ),
                expectedReach = listOf(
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
                ),
            ),
            Read(
                listOf("..t.~.", ".h#~..", "dxw...", ".#t.h."),
                party = listOf(Square(0, 0)),
                monsters = listOf(Square(5, 3)),
                expectedCover = listOf("000555", "002255", "022252", "002222"),
                expectedReach = listOf(
                    "0,1/5/0,1", "1,0/5/1,0", "1,1/5/1,1", "0,2/10/0,1>0,2", "1,2/10/0,1>1,2", "2,0/10/1,0>2,0",
                    "2,2/10/1,1>2,2", "0,3/15/0,1>0,2>0,3", "2,3/15/0,1>1,2>2,3", "3,0/15/1,0>2,0>3,0",
                    "3,1/20/1,0>2,0>3,1", "3,2/15/1,1>2,2>3,2", "3,3/15/1,1>2,2>3,3", "4,0/25/1,0>2,0>3,0>4,0",
                    "4,1/20/1,0>2,0>3,0>4,1", "4,2/20/1,1>2,2>3,2>4,2", "4,3/20/1,1>2,2>3,2>4,3",
                    "5,0/25/1,0>2,0>3,0>4,1>5,0", "5,1/25/1,0>2,0>3,0>4,1>5,1", "5,2/25/1,0>2,0>3,0>4,1>5,2",
                    "5,3/25/1,1>2,2>3,2>4,2>5,3",
                ),
            ),
            Read(
                listOf("dd~~xx", "wwhhtt", "..##..", "~h.t.w"),
                party = listOf(Square(0, 3), Square(1, 0)),
                monsters = listOf(Square(5, 0)),
                expectedCover = listOf("002225", "00225T", "002222", "002255"),
                expectedReach = listOf(
                    "0,2/5/0,2", "1,2/5/1,2", "1,3/5/1,3", "0,1/10/0,2>0,1", "1,1/10/0,2>1,1", "2,1/10/1,2>2,1",
                    "2,3/10/1,2>2,3", "0,0/15/0,2>0,1>0,0", "1,0/15/0,2>0,1>1,0", "2,0/20/0,2>1,1>2,0",
                    "3,0/20/1,2>2,1>3,0", "3,1/15/1,2>2,1>3,1", "3,3/15/1,2>2,3>3,3", "4,0/20/1,2>2,1>3,1>4,0",
                    "4,1/20/1,2>2,1>3,1>4,1", "4,2/20/1,2>2,1>3,1>4,2", "4,3/20/1,2>2,3>3,3>4,3",
                    "5,0/25/1,2>2,1>3,1>4,0>5,0", "5,1/25/1,2>2,1>3,1>4,0>5,1", "5,2/25/1,2>2,1>3,1>4,1>5,2",
                    "5,3/25/1,2>2,1>3,1>4,2>5,3",
                ),
            ),
        )
        val expected = table.map { it.expectedCover to it.expectedReach }

        // When
        val actual = table.map { row ->
            val terrain = battlemapOf(row.codes, row.party, row.monsters).terrain
            val from = row.party.first()
            val cover = drawn(terrain.grid) { square -> terrain.cover(from, square, emptySet()).code() }
            val reach = terrain.reachable(
                from, 30, blocked = squaresOf(row.codes, "#").toSet(), occupied = emptySet(), squeeze = false,
            )
            cover to reach.map { it.text() }
        }

        // Then
        assertEquals(expected, actual)
    }
}
