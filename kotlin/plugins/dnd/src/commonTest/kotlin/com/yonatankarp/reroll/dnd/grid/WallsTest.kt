package com.yonatankarp.reroll.dnd.grid

import com.yonatankarp.reroll.dnd.grid.Walls.Corner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d4a.ts (openedCorners, cutsCorner), which printed
// the table. The corners are opened by Terrain.opening, on walls: tested here with the walls they change.
class WallsTest {
    private class Row(val rows: List<String>, val expected: Set<Corner>)

    @Test
    fun cornersAreOpenedRoundByRoundUntilThePartyCanWalkToAFoe() {
        // Given: # walls, P the party's start squares, F the foes'
        val table = listOf(
            Row(listOf("P..#.", "..#..", ".#...", "#...F"), expected = setOf(Corner(3, 1), Corner(2, 2), Corner(1, 3))),
            Row(listOf("P#", "#F"), expected = setOf(Corner(1, 1))),
            Row(listOf("P#.", "#.#", ".#F"), expected = setOf(Corner(1, 1), Corner(2, 1), Corner(1, 2), Corner(2, 2))),
            Row(
                listOf("P#..", "#.#.", ".#.#", "..#F"),
                expected = setOf(Corner(1, 1), Corner(2, 1), Corner(1, 2), Corner(2, 2), Corner(3, 3)),
            ),
            Row(listOf("P.", ".F"), expected = emptySet()),
            Row(listOf("P#F"), expected = emptySet()),
            Row(listOf("P#", "#."), expected = emptySet()),
            Row(listOf("P#.", "##.", "..F"), expected = emptySet()),
            Row(listOf("P#F", "#.."), expected = setOf(Corner(1, 1))),
            Row(listOf("F#.", "#P#", ".#F"), expected = setOf(Corner(1, 1), Corner(2, 1), Corner(1, 2), Corner(2, 2))),
            Row(listOf("P#.", "#F#", ".#P"), expected = setOf(Corner(1, 1), Corner(2, 2))),
            Row(
                listOf("P#.#.", "#.#.#", ".#.#F"),
                expected = setOf(
                    Corner(1, 1), Corner(2, 1), Corner(1, 2), Corner(2, 2), Corner(3, 1), Corner(3, 2), Corner(4, 1),
                    Corner(4, 2),
                ),
            ),
            Row(
                listOf("P.#..", ".#.#.", "#...#", ".#.#.", "..#F."),
                expected = setOf(
                    Corner(2, 1), Corner(1, 2), Corner(3, 1), Corner(4, 2), Corner(1, 3), Corner(4, 3), Corner(2, 4),
                    Corner(3, 4),
                ),
            ),
            Row(listOf("P#.", "#..", "..F", "#..", "P#."), expected = setOf(Corner(1, 1), Corner(1, 4))),
            Row(listOf(".#P", "#..", "F.."), expected = emptySet()),
            Row(listOf("F..", "#..", "P#."), expected = setOf(Corner(1, 2))),
            Row(listOf("..F", "..#", ".#P"), expected = setOf(Corner(2, 2))),
            Row(listOf("P#F#", "#.#."), expected = setOf(Corner(1, 1), Corner(2, 1))),
            Row(listOf("#P", "F#"), expected = setOf(Corner(1, 1))),
            Row(listOf("P#", "#F", "P#"), expected = setOf(Corner(1, 1), Corner(1, 2))),
            Row(listOf("PP#", "##F"), expected = setOf(Corner(2, 1))),
            Row(listOf("P.......#F", ".......#.."), expected = setOf(Corner(8, 1))),
            Row(listOf("P.F", "..#", ".#F"), expected = emptySet()),
            Row(listOf("##.#F", "#P.#."), expected = emptySet()),
            Row(listOf("P.#F", "###.", "F#.."), expected = emptySet()),
            Row(listOf("P......#F", "......#.."), expected = setOf(Corner(7, 1))),
            Row(ROAD.marked('P', Square(2, 5)).marked('F', Square(9, 5)), expected = emptySet()),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            terrainOf(row.rows).opening(squaresOf(row.rows, "P"), squaresOf(row.rows, "F")).walls.openCorners
        }

        // Then
        assertEquals(expected, actual)
    }

    // "P#F/#.." opens the corner at 1,1 (the table above). A corner opened before, here one no wall is at, is not
    // carried over: a fight opens corners on the map's walls as they were drawn.
    @Test
    fun cornersAreOpenedOnTheWallsAloneWhateverWasOpenedBefore() {
        // Given
        val rows = listOf("P#F", "#..")
        val before = terrainOf(rows, openCorners = setOf(Corner(2, 1)))
        val expected = setOf(Corner(1, 1))

        // When
        val actual = before.opening(squaresOf(rows, "P"), squaresOf(rows, "F")).walls.openCorners

        // Then
        assertEquals(expected, actual)
    }

    // The step from 0,0 to 1,1 between walls at 1,0 and 0,1 cuts their corner, and does not once the corner at 1,1
    // is opened: the oracle's "s#/#." rows.
    @Test
    fun whatIsAddedToTheSetsItWasBuiltFromLaterChangesNothing() {
        // Given
        val squares = mutableSetOf(Square(1, 0), Square(0, 1))
        val openCorners = mutableSetOf<Corner>()
        val walls = Walls(squares, openCorners)
        val expected = true

        // When
        squares.clear()
        openCorners += Corner(1, 1)
        val actual = walls.cutsCorner(Square(0, 0), Square(1, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aStepThatIsNotToANeighbouringSquareIsRefused() {
        // Given
        val walls = wallsOf(listOf("..."), "#")
        val expected = "A step goes to a neighbouring square, not from Square(x=0, y=0) to Square(x=2, y=0)"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { walls.cutsCorner(Square(0, 0), Square(2, 0)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aCornerOnTheGridsTopOrLeftEdgeCannotBeBuilt() {
        // Given
        val refused = listOf(0 to 1, 1 to 0, -1 to 3)
        val expected = listOf(
            "Four squares don't meet at 0, 1", "Four squares don't meet at 1, 0", "Four squares don't meet at -1, 3",
        )

        // When
        val actual = refused.map { (x, y) -> assertFailsWith<IllegalArgumentException> { Corner(x, y) }.message }

        // Then
        assertEquals<List<String?>>(expected, actual)
    }
}
