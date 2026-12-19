package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Walls.Corner
import com.yonatankarp.reroll.dnd.grid.squaresOf
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.grid.wallsOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WallsTest {
    // "P#F/#.." opens the corner at 1,1 (OpeningCornersTest). A corner opened before, here one no wall is at, is not
    // carried over: a fight opens corners on the map's walls as they were drawn.
    @Test
    fun `corners are opened on the walls alone whatever was opened before`() {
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
    // is opened.
    @Test
    fun `what is added to the sets it was built from later changes nothing`() {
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
    fun `a step that is not to a neighbouring square is refused`() {
        // Given
        val walls = wallsOf(listOf("..."), "#")
        val expected = "A step goes to a neighbouring square, not from Square(x=0, y=0) to Square(x=2, y=0)"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { walls.cutsCorner(Square(0, 0), Square(2, 0)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a corner on the grids top or left edge cannot be built`() {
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
