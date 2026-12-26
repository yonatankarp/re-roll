package com.yonatankarp.reroll.dnd.grid.area

import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Cone
import com.yonatankarp.reroll.dnd.grid.drawnOn
import kotlin.test.Test
import kotlin.test.assertEquals

// Each field is drawn with # on the squares the area covers and @ on its caster where the area leaves the caster out.
class AreaConeTest {
    // Burning hands: 5 feet wide 5 feet out, so one square at first, and three where it is 15 feet wide. Its second
    // square's neighbours are a quarter covered, so left out.
    @Test
    fun `a cone from its caster widens as it goes`() {
        // Given
        val field = GridSize(6, 7)
        val caster = Square(1, 3)
        val expected = listOf(
            "......",
            "......",
            "....#.",
            ".@###.",
            "....#.",
            "......",
            "......",
        )

        // When
        val actual = Area.fromSelf(Cone(15), caster, Direction.East).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cone from its caster points the way the caster aims it`() {
        // Given
        val field = GridSize(9, 9)
        val caster = Square(4, 4)
        val table = listOf(
            Direction.North to listOf(
                ".........",
                "...###...",
                "....#....",
                "....#....",
                "....@....",
                ".........",
                ".........",
                ".........",
                ".........",
            ),
            Direction.NorthEast to listOf(
                ".........",
                "......#..",
                ".....###.",
                ".....##..",
                "....@....",
                ".........",
                ".........",
                ".........",
                ".........",
            ),
            Direction.East to listOf(
                ".........",
                ".........",
                ".........",
                ".......#.",
                "....@###.",
                ".......#.",
                ".........",
                ".........",
                ".........",
            ),
            Direction.SouthEast to listOf(
                ".........",
                ".........",
                ".........",
                ".........",
                "....@....",
                ".....##..",
                ".....###.",
                "......#..",
                ".........",
            ),
            Direction.South to listOf(
                ".........",
                ".........",
                ".........",
                ".........",
                "....@....",
                "....#....",
                "....#....",
                "...###...",
                ".........",
            ),
            Direction.SouthWest to listOf(
                ".........",
                ".........",
                ".........",
                ".........",
                "....@....",
                "..##.....",
                ".###.....",
                "..#......",
                ".........",
            ),
            Direction.West to listOf(
                ".........",
                ".........",
                ".........",
                ".#.......",
                ".###@....",
                ".#.......",
                ".........",
                ".........",
                ".........",
            ),
            Direction.NorthWest to listOf(
                ".........",
                "..#......",
                ".###.....",
                "..##.....",
                "....@....",
                ".........",
                ".........",
                ".........",
                ".........",
            ),
        )
        val expected = table.map { (_, covered) -> covered }

        // When
        val actual = table.map { (toward, _) -> Area.fromSelf(Cone(15), caster, toward).drawnOn(field, caster) }

        // Then
        assertEquals(expected, actual)
    }

    // The square before its caster is exactly half covered, which is enough.
    @Test
    fun `a 5-foot cone covers only the square before its caster`() {
        // Given
        val field = GridSize(5, 5)
        val caster = Square(2, 2)
        val expected = listOf(
            ".....",
            ".....",
            "..@#.",
            ".....",
            ".....",
        )

        // When
        val actual = Area.fromSelf(Cone(5), caster, Direction.East).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a longer cone reaches further and spreads wider`() {
        // Given
        val field = GridSize(9, 8)
        val caster = Square(4, 0)
        val expected = listOf(
            "....@....",
            "....#....",
            "....#....",
            "...###...",
            "...###...",
            "..#####..",
            "..#####..",
            ".........",
        )

        // When
        val actual = Area.fromSelf(Cone(30), caster, Direction.South).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    // The square before its caster is only about a third covered this way, so left out.
    @Test
    fun `a cone aimed at a far square points at it`() {
        // Given
        val field = GridSize(9, 9)
        val caster = Square(1, 3)
        val aim = Square(4, 4)
        val expected = listOf(
            ".........",
            ".........",
            ".........",
            ".@.#####.",
            "...#####.",
            "....####.",
            ".....##..",
            "......#..",
            ".........",
        )

        // When
        val actual = Area.aimedAt(Cone(30), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cone aimed between two compass points lies between them`() {
        // Given
        val field = GridSize(7, 7)
        val caster = Square(5, 5)
        val aim = Square(2, 1)
        val expected = listOf(
            ".......",
            ".......",
            "...##..",
            "...##..",
            "....#..",
            ".....@.",
            ".......",
        )

        // When
        val actual = Area.aimedAt(Cone(15), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cone aimed at its casters own square covers nothing`() {
        // Given
        val field = GridSize(5, 5)
        val caster = Square(2, 2)
        val expected = listOf(
            ".....",
            ".....",
            "..@..",
            ".....",
            ".....",
        )

        // When
        val actual = Area.aimedAt(Cone(15), caster, caster).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }
}
