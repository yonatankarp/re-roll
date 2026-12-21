package com.yonatankarp.reroll.dnd.grid.area

import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Line
import com.yonatankarp.reroll.dnd.grid.drawnOn
import kotlin.test.Test
import kotlin.test.assertEquals

// Each field is drawn with # on the squares the area covers and @ on its caster where the area leaves the caster out.
class AreaLineTest {
    @Test
    fun `a line runs from its caster the way it is aimed`() {
        // Given
        val field = GridSize(9, 3)
        val caster = Square(1, 1)
        val expected = listOf(
            ".........",
            ".@######.",
            ".........",
        )

        // When
        val actual = Area.fromSelf(Line(30, 5), caster, Direction.East).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line from its caster points the way the caster aims it`() {
        // Given
        val field = GridSize(9, 9)
        val caster = Square(4, 4)
        val table = listOf(
            Direction.North to listOf(
                ".........",
                "....#....",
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
                ".........",
                ".....##..",
                "....###..",
                "....@#...",
                ".........",
                ".........",
                ".........",
                ".........",
            ),
            Direction.East to listOf(
                ".........",
                ".........",
                ".........",
                ".........",
                "....@###.",
                ".........",
                ".........",
                ".........",
                ".........",
            ),
            Direction.SouthEast to listOf(
                ".........",
                ".........",
                ".........",
                ".........",
                "....@#...",
                "....###..",
                ".....##..",
                ".........",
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
                "....#....",
                ".........",
            ),
            Direction.SouthWest to listOf(
                ".........",
                ".........",
                ".........",
                ".........",
                "...#@....",
                "..###....",
                "..##.....",
                ".........",
                ".........",
            ),
            Direction.West to listOf(
                ".........",
                ".........",
                ".........",
                ".........",
                ".###@....",
                ".........",
                ".........",
                ".........",
                ".........",
            ),
            Direction.NorthWest to listOf(
                ".........",
                ".........",
                "..##.....",
                "..###....",
                "...#@....",
                ".........",
                ".........",
                ".........",
                ".........",
            ),
        )
        val expected = table.map { (_, covered) -> covered }

        // When
        val actual = table.map { (toward, _) -> Area.fromSelf(Line(15, 5), caster, toward).drawnOn(field, caster) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 5-foot line covers the square before its caster`() {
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
        val actual = Area.fromSelf(Line(5, 5), caster, Direction.East).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wider line covers more squares to each side`() {
        // Given: the caster stands on the west edge and aims east
        val field = GridSize(8, 13)
        val caster = Square(0, 6)
        val table = listOf(
            Line(30, 5) to listOf(
                "........",
                "........",
                "........",
                "........",
                "........",
                "........",
                "@######.",
                "........",
                "........",
                "........",
                "........",
                "........",
                "........",
            ),
            Line(30, 10) to listOf(
                "........",
                "........",
                "........",
                "........",
                "........",
                ".######.",
                "@######.",
                ".######.",
                "........",
                "........",
                "........",
                "........",
                "........",
            ),
            Line(30, 20) to listOf(
                "........",
                "........",
                "........",
                "........",
                ".######.",
                ".######.",
                "@######.",
                ".######.",
                ".######.",
                "........",
                "........",
                "........",
                "........",
            ),
            Line(30, 50) to listOf(
                "........",
                ".######.",
                ".######.",
                ".######.",
                ".######.",
                ".######.",
                "@######.",
                ".######.",
                ".######.",
                ".######.",
                ".######.",
                ".######.",
                "........",
            ),
        )
        val expected = table.map { (_, covered) -> covered }

        // When
        val actual = table.map { (shape, _) -> Area.fromSelf(shape, caster, Direction.East).drawnOn(field, caster) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wide line aimed along a diagonal covers the squares to each side of it`() {
        // Given
        val field = GridSize(9, 9)
        val caster = Square(1, 1)
        val expected = listOf(
            ".........",
            ".@#......",
            ".###.....",
            "..###....",
            "...###...",
            "....###..",
            ".....#...",
            ".........",
            ".........",
        )

        // When
        val actual = Area.fromSelf(Line(30, 10), caster, Direction.SouthEast).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line aimed at a far square points at it`() {
        // Given
        val field = GridSize(9, 5)
        val caster = Square(1, 1)
        val aim = Square(4, 2)
        val expected = listOf(
            ".........",
            ".@##.....",
            "..#####..",
            ".....###.",
            ".........",
        )

        // When
        val actual = Area.aimedAt(Line(30, 5), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line aimed between two compass points lies between them`() {
        // Given
        val field = GridSize(7, 8)
        val caster = Square(5, 7)
        val aim = Square(2, 3)
        val expected = listOf(
            ".......",
            ".......",
            ".##....",
            "..#....",
            "..##...",
            "...##..",
            "....##.",
            ".....@.",
        )

        // When
        val actual = Area.aimedAt(Line(30, 5), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wide line aimed at a far square points at it`() {
        // Given
        val field = GridSize(9, 9)
        val caster = Square(2, 7)
        val aim = Square(4, 4)
        val expected = listOf(
            ".........",
            "....#....",
            "....###..",
            "...####..",
            "..#####..",
            "..####...",
            ".####....",
            "..@##....",
            ".........",
        )

        // When
        val actual = Area.aimedAt(Line(30, 15), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line aimed at its casters own square covers nothing`() {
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
        val actual = Area.aimedAt(Line(30, 5), caster, caster).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }
}
