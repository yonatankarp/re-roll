package com.yonatankarp.reroll.dnd.grid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d4a.ts (nearestOpen, placeOnMap), which printed
// the tables.
class GridSizeTest {
    private class Near(
        val rows: List<String>,
        val from: Square,
        val expected: Square?,
        val alsoTaken: Set<Square> = emptySet(),
    )

    private class Listed(
        val grid: GridSize,
        val starts: List<Square>,
        val taken: Set<Square>,
        val creatures: Int,
        val expected: Map<String, Square>,
    )

    private class Placed(
        val rows: List<String>,
        val party: Int,
        val foes: Int,
        val expectedParty: Map<String, Square>,
        val expectedFoes: Map<String, Square>,
    )

    @Test
    fun aGridWithNoSquaresCannotBeBuilt() {
        // Given
        val refused = listOf(0 to 1, 1 to 0, -1 to 5)
        val expected = listOf(
            "A grid can't be 0 by 1 squares", "A grid can't be 1 by 0 squares", "A grid can't be -1 by 5 squares",
        )

        // When
        val actual = refused.map { (width, height) ->
            assertFailsWith<IllegalArgumentException> { GridSize(width, height) }.message
        }

        // Then
        assertEquals<List<String?>>(expected, actual)
    }

    @Test
    fun theNearestOpenSquareIsTheFirstFoundRingByRing() {
        // Given: o and O are taken squares, and the search starts from `from`
        val table = listOf(
            Near(listOf("s.."), from = Square(0, 0), expected = Square(0, 0)),
            Near(listOf("O.."), from = Square(0, 0), expected = Square(1, 0)),
            Near(listOf("Oo.", "..."), from = Square(0, 0), expected = Square(0, 1)),
            Near(listOf("Oo.", "o.."), from = Square(0, 0), expected = Square(1, 1)),
            Near(listOf("Oo.", "oo."), from = Square(0, 0), expected = Square(2, 0)),
            Near(listOf("ooo", "oOo", "oo."), from = Square(1, 1), expected = Square(2, 2)),
            Near(listOf("ooo", "oOo", "ooo"), from = Square(1, 1), expected = null),
            Near(listOf("o.o", "oOo", "ooo"), from = Square(1, 1), expected = Square(1, 0)),
            Near(listOf("ooo", ".Oo", "ooo"), from = Square(1, 1), expected = Square(0, 1)),
            Near(listOf("ooo", "oO.", "ooo"), from = Square(1, 1), expected = Square(2, 1)),
            Near(listOf("ooo", "oOo", "o.o"), from = Square(1, 1), expected = Square(1, 2)),
            Near(listOf("ooo", "oOo", ".o."), from = Square(1, 1), expected = Square(0, 2)),
            Near(listOf(".oo", "oOo", "oo."), from = Square(1, 1), expected = Square(0, 0)),
            Near(listOf("oo.", "oOo", ".oo"), from = Square(1, 1), expected = Square(0, 2)),
            Near(listOf("ooooo", "ooooo", "ooOoo", "ooooo", ".ooo."), from = Square(2, 2), expected = Square(0, 4)),
            Near(listOf("oooo.", "ooooo", "ooOoo", "ooooo", ".oooo"), from = Square(2, 2), expected = Square(0, 4)),
            Near(listOf("o...."), from = Square(0, 0), expected = Square(1, 0)),
            Near(listOf("oooo."), from = Square(0, 0), expected = Square(4, 0)),
            Near(listOf("O"), from = Square(0, 0), expected = null),
            Near(listOf("oo", "oo"), from = Square(5, 5), alsoTaken = setOf(Square(5, 5)), expected = null),
            Near(listOf("o.", "oo"), from = Square(5, 5), alsoTaken = setOf(Square(5, 5)), expected = null),
            Near(listOf("oo", "oo"), from = Square(2, 2), alsoTaken = setOf(Square(2, 2)), expected = null),
            Near(listOf("oo", "oo"), from = Square(2, 0), alsoTaken = setOf(Square(2, 0)), expected = null),
            Near(listOf("oo", "oo"), from = Square(5, 5), expected = Square(5, 5)),
            Near(listOf("..", ".."), from = Square(2, 2), expected = Square(2, 2)),
            Near(listOf("oo", "oo"), from = Square(2, 1), expected = Square(2, 1)),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            gridOf(row.rows).nearestOpen(row.from, squaresOf(row.rows, "oO").toSet() + row.alsoTaken)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun creaturesTakeTheirStartSquaresAndTheRestTheNearestOpenOneToTheLast() {
        // Given: # is taken, 1 to 9 are the party's start squares in order and a to i the foes', who are placed second
        val table = listOf(
            Placed(
                ROADSIDE,
                party = 4, foes = 3,
                expectedParty = mapOf(
                    "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
                ),
                expectedFoes = mapOf("e1" to Square(9, 4), "e2" to Square(9, 6), "e3" to Square(10, 5)),
            ),
            Placed(
                ROADSIDE,
                party = 1, foes = 1,
                expectedParty = mapOf("p1" to Square(2, 4)),
                expectedFoes = mapOf("e1" to Square(9, 4)),
            ),
            Placed(
                ROADSIDE,
                party = 5, foes = 4,
                expectedParty = mapOf(
                    "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
                    "p5" to Square(3, 4),
                ),
                expectedFoes = mapOf(
                    "e1" to Square(9, 4), "e2" to Square(9, 6), "e3" to Square(10, 5), "e4" to Square(4, 1),
                ),
            ),
            Placed(
                ROADSIDE,
                party = 7, foes = 6,
                expectedParty = mapOf(
                    "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
                    "p5" to Square(3, 4), "p6" to Square(3, 6), "p7" to Square(4, 4),
                ),
                expectedFoes = mapOf(
                    "e1" to Square(9, 4), "e2" to Square(9, 6), "e3" to Square(10, 5), "e4" to Square(4, 1),
                    "e5" to Square(12, 1), "e6" to Square(1, 3),
                ),
            ),
            Placed(
                ROADSIDE,
                party = 0, foes = 2,
                expectedParty = emptyMap(),
                expectedFoes = mapOf("e1" to Square(9, 4), "e2" to Square(9, 6)),
            ),
            Placed(
                ROADSIDE,
                party = 14, foes = 0,
                expectedParty = mapOf(
                    "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
                    "p5" to Square(3, 4), "p6" to Square(3, 6), "p7" to Square(4, 4), "p8" to Square(4, 5),
                    "p9" to Square(4, 6), "p10" to Square(1, 3), "p11" to Square(1, 4), "p12" to Square(1, 5),
                    "p13" to Square(2, 3), "p14" to Square(3, 3),
                ),
                expectedFoes = emptyMap(),
            ),
            Placed(
                listOf("1#a", "###"),
                party = 1, foes = 1,
                expectedParty = mapOf("p1" to Square(0, 0)),
                expectedFoes = mapOf("e1" to Square(2, 0)),
            ),
            Placed(
                listOf("1#a", "###"),
                party = 2, foes = 2,
                expectedParty = mapOf("p1" to Square(0, 0), "p2" to Square(2, 0)),
                expectedFoes = emptyMap(),
            ),
            Placed(
                listOf("1.#", "###"),
                party = 3, foes = 0,
                expectedParty = mapOf("p1" to Square(0, 0), "p2" to Square(1, 0)),
                expectedFoes = emptyMap(),
            ),
            Placed(
                listOf("#..", "..."),
                party = 2, foes = 0,
                expectedParty = mapOf("p1" to Square(0, 1), "p2" to Square(1, 0)),
                expectedFoes = emptyMap(),
            ),
            Placed(
                listOf("#.#", "###"),
                party = 3, foes = 0,
                expectedParty = mapOf("p1" to Square(1, 0)),
                expectedFoes = emptyMap(),
            ),
            Placed(
                listOf("12", "a."),
                party = 2, foes = 2,
                expectedParty = mapOf("p1" to Square(0, 0), "p2" to Square(1, 0)),
                expectedFoes = mapOf("e1" to Square(0, 1), "e2" to Square(1, 1)),
            ),
            Placed(
                listOf("1a", ".."),
                party = 3, foes = 2,
                expectedParty = mapOf("p1" to Square(0, 0), "p2" to Square(0, 1), "p3" to Square(1, 0)),
                expectedFoes = mapOf("e1" to Square(1, 1)),
            ),
            Placed(
                listOf("...", "..."),
                party = 1, foes = 0,
                expectedParty = mapOf("p1" to Square(0, 0)),
                expectedFoes = emptyMap(),
            ),
            Placed(
                listOf("...", "..."),
                party = 3, foes = 2,
                expectedParty = mapOf("p1" to Square(0, 0), "p2" to Square(0, 1), "p3" to Square(1, 0)),
                expectedFoes = mapOf("e1" to Square(1, 1), "e2" to Square(2, 0)),
            ),
            Placed(
                listOf("1.2", "..."),
                party = 4, foes = 0,
                expectedParty = mapOf(
                    "p1" to Square(0, 0), "p2" to Square(2, 0), "p3" to Square(1, 0), "p4" to Square(1, 1),
                ),
                expectedFoes = emptyMap(),
            ),
            Placed(
                listOf("2.1", "..."),
                party = 4, foes = 0,
                expectedParty = mapOf(
                    "p1" to Square(2, 0), "p2" to Square(0, 0), "p3" to Square(0, 1), "p4" to Square(1, 0),
                ),
                expectedFoes = emptyMap(),
            ),
            Placed(
                listOf("1..", "..2", "3.."),
                party = 6, foes = 0,
                expectedParty = mapOf(
                    "p1" to Square(0, 0), "p2" to Square(2, 1), "p3" to Square(0, 2), "p4" to Square(0, 1),
                    "p5" to Square(1, 1), "p6" to Square(1, 2),
                ),
                expectedFoes = emptyMap(),
            ),
        )
        val expected = table.map { it.expectedParty to it.expectedFoes }

        // When
        val actual = table.map { row ->
            val grid = gridOf(row.rows)
            val taken = squaresOf(row.rows, "#").toSet()
            val party = grid.place(actors("p", row.party), squaresOf(row.rows, "123456789"), taken)
            val foes = grid.place(actors("e", row.foes), squaresOf(row.rows, "abcdefghi"), taken + party.values)
            party.byName() to foes.byName()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aTakenStartIsPassedOverAndAStartOffTheGridIsTakenAsListed() {
        // Given: the creatures p1, p2… in order, each with the start listed at its place
        val table = listOf(
            Listed(
                GridSize(4, 1), creatures = 3,
                starts = listOf(Square(0, 0), Square(1, 0), Square(3, 0)),
                taken = setOf(Square(1, 0)),
                expected = mapOf("p1" to Square(0, 0), "p2" to Square(3, 0), "p3" to Square(2, 0)),
            ),
            Listed(
                GridSize(4, 1), creatures = 3,
                starts = listOf(Square(0, 0), Square(0, 0), Square(3, 0)),
                taken = emptySet(),
                expected = mapOf("p1" to Square(0, 0), "p2" to Square(3, 0), "p3" to Square(2, 0)),
            ),
            Listed(
                GridSize(4, 1), creatures = 1,
                starts = listOf(Square(0, 0), Square(1, 0), Square(3, 0)),
                taken = setOf(Square(0, 0)),
                expected = mapOf("p1" to Square(3, 0)),
            ),
            Listed(
                GridSize(4, 1), creatures = 2,
                starts = listOf(Square(0, 0), Square(1, 0), Square(3, 0)),
                taken = setOf(Square(0, 0)),
                expected = mapOf("p1" to Square(3, 0), "p2" to Square(1, 0)),
            ),
            Listed(
                GridSize(4, 1), creatures = 1,
                starts = listOf(Square(0, 0), Square(1, 0), Square(3, 0)),
                taken = setOf(Square(0, 0), Square(3, 0)),
                expected = mapOf("p1" to Square(2, 0)),
            ),
            Listed(
                GridSize(4, 1), creatures = 2,
                starts = listOf(Square(0, 0), Square(1, 0), Square(3, 0)),
                taken = setOf(Square(1, 0)),
                expected = mapOf("p1" to Square(0, 0), "p2" to Square(3, 0)),
            ),
            Listed(
                GridSize(3, 3), creatures = 2,
                starts = listOf(Square(9, 9), Square(0, 0), Square(9, 9)),
                taken = setOf(Square(9, 9)),
                expected = mapOf("p2" to Square(0, 0)),
            ),
            Listed(
                GridSize(3, 3), creatures = 3,
                starts = listOf(Square(9, 9), Square(0, 0), Square(9, 9)),
                taken = setOf(Square(9, 9)),
                expected = mapOf("p2" to Square(0, 0)),
            ),
            Listed(
                GridSize(3, 3), creatures = 1,
                starts = listOf(Square(5, 5)),
                taken = emptySet(),
                expected = mapOf("p1" to Square(5, 5)),
            ),
            Listed(
                GridSize(3, 3), creatures = 2,
                starts = listOf(Square(5, 5)),
                taken = emptySet(),
                expected = mapOf("p1" to Square(5, 5)),
            ),
            Listed(
                GridSize(3, 3), creatures = 1,
                starts = listOf(Square(5, 5), Square(0, 0)),
                taken = emptySet(),
                expected = mapOf("p1" to Square(5, 5)),
            ),
            Listed(
                GridSize(3, 3), creatures = 3,
                starts = listOf(Square(5, 5), Square(0, 0)),
                taken = emptySet(),
                expected = mapOf("p1" to Square(5, 5), "p2" to Square(0, 0), "p3" to Square(0, 1)),
            ),
            Listed(
                GridSize(3, 3), creatures = 3,
                starts = listOf(Square(0, 0), Square(5, 5)),
                taken = emptySet(),
                expected = mapOf("p1" to Square(0, 0), "p2" to Square(5, 5)),
            ),
            Listed(
                GridSize(3, 3), creatures = 2,
                starts = listOf(Square(3, 0)),
                taken = emptySet(),
                expected = mapOf("p1" to Square(3, 0), "p2" to Square(2, 0)),
            ),
            Listed(
                GridSize(3, 3), creatures = 1,
                starts = listOf(Square(3, 3)),
                taken = setOf(Square(3, 3)),
                expected = mapOf("p1" to Square(2, 2)),
            ),
            Listed(
                GridSize(3, 3), creatures = 3,
                starts = listOf(Square(2, 2), Square(3, 3)),
                taken = emptySet(),
                expected = mapOf("p1" to Square(2, 2), "p2" to Square(3, 3), "p3" to Square(1, 1)),
            ),
            Listed(
                GridSize(1, 1), creatures = 2,
                starts = listOf(Square(0, 0)),
                taken = emptySet(),
                expected = mapOf("p1" to Square(0, 0)),
            ),
            Listed(
                GridSize(1, 1), creatures = 1,
                starts = emptyList(),
                taken = setOf(Square(0, 0)),
                expected = emptyMap(),
            ),
            Listed(
                GridSize(2, 1), creatures = 2,
                starts = emptyList(),
                taken = setOf(Square(0, 0)),
                expected = mapOf("p1" to Square(1, 0)),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row -> row.grid.place(actors("p", row.creatures), row.starts, row.taken).byName() }

        // Then
        assertEquals(expected, actual)
    }
}
