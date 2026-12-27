package com.yonatankarp.reroll.dnd.grid.area

import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Wall
import com.yonatankarp.reroll.dnd.grid.drawnOn
import kotlin.test.Test
import kotlin.test.assertEquals

// Each field is drawn with # on the squares the area covers and @ on its caster where the area leaves the caster out.
class AreaWallTest {
    @Test
    fun `a wall lies across the way to the square aimed at with its middle there`() {
        // Given
        val field = GridSize(9, 5)
        val caster = Square(4, 4)
        val aim = Square(4, 1)
        val expected = listOf(
            ".........",
            ".######..",
            ".........",
            ".........",
            "....@....",
        )

        // When
        val actual = Area.aimedAt(Wall(30, 5), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall aimed east of its caster runs north to south`() {
        // Given
        val field = GridSize(5, 9)
        val caster = Square(0, 4)
        val aim = Square(3, 4)
        val expected = listOf(
            ".....",
            "...#.",
            "...#.",
            "...#.",
            "@..#.",
            "...#.",
            "...#.",
            ".....",
            ".....",
        )

        // When
        val actual = Area.aimedAt(Wall(30, 5), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall aimed along a diagonal runs along the other diagonal`() {
        // Given
        val field = GridSize(9, 9)
        val caster = Square(1, 7)
        val aim = Square(4, 4)
        val expected = listOf(
            ".........",
            ".........",
            "..#......",
            "...#.....",
            "....#....",
            ".....#...",
            "......#..",
            ".@.......",
            ".........",
        )

        // When
        val actual = Area.aimedAt(Wall(30, 5), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall is one square long for each 5 feet of its length`() {
        // Given: aimed north. A wall of an even number of squares reaches one further west than east
        val field = GridSize(15, 4)
        val caster = Square(7, 3)
        val aim = Square(7, 1)
        val table = listOf(
            Wall(5, 5) to listOf(
                "...............",
                ".......#.......",
                "...............",
                ".......@.......",
            ),
            Wall(10, 5) to listOf(
                "...............",
                "......##.......",
                "...............",
                ".......@.......",
            ),
            Wall(15, 5) to listOf(
                "...............",
                "......###......",
                "...............",
                ".......@.......",
            ),
            Wall(20, 5) to listOf(
                "...............",
                ".....####......",
                "...............",
                ".......@.......",
            ),
            Wall(30, 5) to listOf(
                "...............",
                "....######.....",
                "...............",
                ".......@.......",
            ),
            Wall(60, 5) to listOf(
                "...............",
                ".############..",
                "...............",
                ".......@.......",
            ),
        )
        val expected = table.map { (_, covered) -> covered }

        // When
        val actual = table.map { (shape, _) -> Area.aimedAt(shape, caster, aim).drawnOn(field, caster) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thicker wall covers more squares to each side of its line`() {
        // Given
        val field = GridSize(9, 8)
        val caster = Square(4, 7)
        val aim = Square(4, 3)
        val table = listOf(
            Wall(30, 5) to listOf(
                ".........",
                ".........",
                ".........",
                ".######..",
                ".........",
                ".........",
                ".........",
                "....@....",
            ),
            Wall(30, 10) to listOf(
                ".........",
                ".........",
                ".######..",
                "########.",
                ".######..",
                ".........",
                ".........",
                "....@....",
            ),
            Wall(30, 20) to listOf(
                ".........",
                ".######..",
                "########.",
                "#########",
                "########.",
                ".######..",
                ".........",
                "....@....",
            ),
        )
        val expected = table.map { (_, covered) -> covered }

        // When
        val actual = table.map { (shape, _) -> Area.aimedAt(shape, caster, aim).drawnOn(field, caster) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall aimed between the compass points runs along the nearest squares`() {
        // Given
        val field = GridSize(12, 12)
        val caster = Square(5, 6)
        val table = listOf(
            Square(2, 8) to listOf(
                "............",
                "............",
                "............",
                "............",
                "............",
                "............",
                ".....@......",
                ".#..........",
                "..#.........",
                "...#........",
                "............",
                "............",
            ),
            Square(7, 2) to listOf(
                "............",
                "......##....",
                "........##..",
                "............",
                "............",
                "............",
                ".....@......",
                "............",
                "............",
                "............",
                "............",
                "............",
            ),
            Square(10, 7) to listOf(
                "............",
                "............",
                "............",
                "............",
                "............",
                "............",
                ".....@....#.",
                "..........#.",
                ".........#..",
                ".........#..",
                "............",
                "............",
            ),
            Square(4, 1) to listOf(
                ".....##.....",
                "...##.......",
                "............",
                "............",
                "............",
                "............",
                ".....@......",
                "............",
                "............",
                "............",
                "............",
                "............",
            ),
        )
        val expected = table.map { (_, covered) -> covered }

        // When
        val actual = table.map { (aim, _) -> Area.aimedAt(Wall(20, 5), caster, aim).drawnOn(field, caster) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thick wall aimed along a diagonal covers the squares to each side of it`() {
        // Given
        val field = GridSize(11, 11)
        val caster = Square(2, 8)
        val aim = Square(5, 5)
        val expected = listOf(
            "...........",
            "...........",
            "...#.......",
            "..###......",
            "...###.....",
            "....###....",
            ".....###...",
            "......###..",
            "..@....#...",
            "...........",
            "...........",
        )

        // When
        val actual = Area.aimedAt(Wall(30, 10), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall aimed at its casters own square runs east to west through the caster`() {
        // Given
        val field = GridSize(9, 3)
        val caster = Square(4, 1)
        val expected = listOf(
            ".........",
            ".######..",
            ".........",
        )

        // When
        val actual = Area.aimedAt(Wall(30, 5), caster, caster).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall from its caster stands on the square beside the caster`() {
        // Given
        val field = GridSize(7, 3)
        val caster = Square(3, 0)
        val expected = listOf(
            "...@...",
            ".####..",
            ".......",
        )

        // When
        val actual = Area.fromSelf(Wall(20, 5), caster, Direction.South).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }
}
