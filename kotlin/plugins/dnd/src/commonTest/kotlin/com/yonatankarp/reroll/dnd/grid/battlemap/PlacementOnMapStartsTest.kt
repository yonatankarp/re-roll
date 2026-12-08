package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.actors
import com.yonatankarp.reroll.dnd.grid.byName
import kotlin.test.Test
import kotlin.test.assertEquals

// Starts that are taken, listed twice or off the grid. The creatures are p1, p2 and so on, or e1, e2 for monsters.
class PlacementOnMapStartsTest {
    @Test
    fun `a creature whose start is taken stands on the last start and the one listed there beside it`() {
        // Given
        val grid = GridSize(4, 1)
        val starts = listOf(Square(0, 0), Square(1, 0), Square(3, 0))
        val taken = setOf(Square(1, 0))
        val expected = mapOf("p1" to Square(0, 0), "p2" to Square(3, 0), "p3" to Square(2, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 3), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature listed on a start another has taken stands on the last start`() {
        // Given
        val grid = GridSize(4, 1)
        val starts = listOf(Square(0, 0), Square(0, 0), Square(3, 0))
        val taken = emptySet<Square>()
        val expected = mapOf("p1" to Square(0, 0), "p2" to Square(3, 0), "p3" to Square(2, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 3), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lone creature whose start is taken stands on the last start listed`() {
        // Given
        val grid = GridSize(4, 1)
        val starts = listOf(Square(0, 0), Square(1, 0), Square(3, 0))
        val taken = setOf(Square(0, 0))
        val expected = mapOf("p1" to Square(3, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 1), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the second creature keeps its start when the first could not have its own`() {
        // Given
        val grid = GridSize(4, 1)
        val starts = listOf(Square(0, 0), Square(1, 0), Square(3, 0))
        val taken = setOf(Square(0, 0))
        val expected = mapOf("p1" to Square(3, 0), "p2" to Square(1, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 2), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature whose start and the last start are both taken stands beside the last`() {
        // Given
        val grid = GridSize(4, 1)
        val starts = listOf(Square(0, 0), Square(1, 0), Square(3, 0))
        val taken = setOf(Square(0, 0), Square(3, 0))
        val expected = mapOf("p1" to Square(2, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 1), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a taken middle start sends its creature to the last start`() {
        // Given
        val grid = GridSize(4, 1)
        val starts = listOf(Square(0, 0), Square(1, 0), Square(3, 0))
        val taken = setOf(Square(1, 0))
        val expected = mapOf("p1" to Square(0, 0), "p2" to Square(3, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 2), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature whose start and the last start are taken far off the grid gets no square`() {
        // Given
        val grid = GridSize(3, 3)
        val starts = listOf(Square(9, 9), Square(0, 0), Square(9, 9))
        val taken = setOf(Square(9, 9))
        val expected = mapOf("p2" to Square(0, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 2), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a first and a last creature with taken starts far off the grid get no square`() {
        // Given
        val grid = GridSize(3, 3)
        val starts = listOf(Square(9, 9), Square(0, 0), Square(9, 9))
        val taken = setOf(Square(9, 9))
        val expected = mapOf("p2" to Square(0, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 3), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a start off the grid is taken as it is listed`() {
        // Given
        val grid = GridSize(3, 3)
        val starts = listOf(Square(5, 5))
        val taken = emptySet<Square>()
        val expected = mapOf("p1" to Square(5, 5))

        // When
        val actual = Placement.onMap(grid, actors("p", 1), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature too many gets no square when the last start is far off the grid`() {
        // Given
        val grid = GridSize(3, 3)
        val starts = listOf(Square(5, 5))
        val taken = emptySet<Square>()
        val expected = mapOf("p1" to Square(5, 5))

        // When
        val actual = Placement.onMap(grid, actors("p", 2), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature takes its start off the grid though another start is on it`() {
        // Given
        val grid = GridSize(3, 3)
        val starts = listOf(Square(5, 5), Square(0, 0))
        val taken = emptySet<Square>()
        val expected = mapOf("p1" to Square(5, 5))

        // When
        val actual = Placement.onMap(grid, actors("p", 1), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature too many stands beside a last start that is on the grid`() {
        // Given
        val grid = GridSize(3, 3)
        val starts = listOf(Square(5, 5), Square(0, 0))
        val taken = emptySet<Square>()
        val expected = mapOf("p1" to Square(5, 5), "p2" to Square(0, 0), "p3" to Square(0, 1))

        // When
        val actual = Placement.onMap(grid, actors("p", 3), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature too many gets no square when the last of two starts is far off the grid`() {
        // Given
        val grid = GridSize(3, 3)
        val starts = listOf(Square(0, 0), Square(5, 5))
        val taken = emptySet<Square>()
        val expected = mapOf("p1" to Square(0, 0), "p2" to Square(5, 5))

        // When
        val actual = Placement.onMap(grid, actors("p", 3), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature too many steps onto the grid from a last start just past its edge`() {
        // Given
        val grid = GridSize(3, 3)
        val starts = listOf(Square(3, 0))
        val taken = emptySet<Square>()
        val expected = mapOf("p1" to Square(3, 0), "p2" to Square(2, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 2), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature whose taken start is just past the corner stands on the corner square`() {
        // Given
        val grid = GridSize(3, 3)
        val starts = listOf(Square(3, 3))
        val taken = setOf(Square(3, 3))
        val expected = mapOf("p1" to Square(2, 2))

        // When
        val actual = Placement.onMap(grid, actors("p", 1), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature too many passes the taken corner to the square behind it`() {
        // Given
        val grid = GridSize(3, 3)
        val starts = listOf(Square(2, 2), Square(3, 3))
        val taken = emptySet<Square>()
        val expected = mapOf("p1" to Square(2, 2), "p2" to Square(3, 3), "p3" to Square(1, 1))

        // When
        val actual = Placement.onMap(grid, actors("p", 3), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster whose start the party took stands on the one square left and the next is not placed`() {
        // Given
        val grid = GridSize(2, 2)
        val starts = listOf(Square(1, 0))
        val taken = setOf(Square(0, 0), Square(0, 1), Square(1, 0))
        val expected = mapOf("e1" to Square(1, 1))

        // When
        val actual = Placement.onMap(grid, actors("e", 2), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grid of one square holds one creature of two`() {
        // Given
        val grid = GridSize(1, 1)
        val starts = listOf(Square(0, 0))
        val taken = emptySet<Square>()
        val expected = mapOf("p1" to Square(0, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 2), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature is not placed on a grid whose one square is taken`() {
        // Given
        val grid = GridSize(1, 1)
        val starts = emptyList<Square>()
        val taken = setOf(Square(0, 0))
        val expected = emptyMap<String, Square>()

        // When
        val actual = Placement.onMap(grid, actors("p", 1), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one of two creatures stands on the one square left of two`() {
        // Given
        val grid = GridSize(2, 1)
        val starts = emptyList<Square>()
        val taken = setOf(Square(0, 0))
        val expected = mapOf("p1" to Square(1, 0))

        // When
        val actual = Placement.onMap(grid, actors("p", 2), starts, taken).byName()

        // Then
        assertEquals(expected, actual)
    }
}
