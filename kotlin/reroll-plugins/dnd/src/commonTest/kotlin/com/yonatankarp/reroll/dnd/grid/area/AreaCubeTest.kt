package com.yonatankarp.reroll.dnd.grid.area

import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Cube
import com.yonatankarp.reroll.dnd.grid.drawnOn
import kotlin.test.Test
import kotlin.test.assertEquals

// Each field is drawn with # on the squares the area covers and @ on its caster where the area leaves the caster out.
class AreaCubeTest {
    @Test
    fun `a cube aimed at a square is centred on it`() {
        // Given
        val field = GridSize(11, 7)
        val caster = Square(1, 3)
        val aim = Square(7, 3)
        val expected = listOf(
            "...........",
            ".....#####.",
            ".....#####.",
            ".@...#####.",
            ".....#####.",
            ".....#####.",
            "...........",
        )

        // When
        val actual = Area.aimedAt(Cube(20), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube reaches half its side each way in whole squares and never less than one`() {
        // Given: the caster stands in the north-west corner and aims at the middle of the field
        val field = GridSize(9, 9)
        val caster = Square(0, 0)
        val aim = Square(4, 4)
        val table = listOf(
            Cube(5) to listOf(
                "@........",
                ".........",
                ".........",
                "...###...",
                "...###...",
                "...###...",
                ".........",
                ".........",
                ".........",
            ),
            Cube(10) to listOf(
                "@........",
                ".........",
                ".........",
                "...###...",
                "...###...",
                "...###...",
                ".........",
                ".........",
                ".........",
            ),
            Cube(15) to listOf(
                "@........",
                ".........",
                ".........",
                "...###...",
                "...###...",
                "...###...",
                ".........",
                ".........",
                ".........",
            ),
            Cube(20) to listOf(
                "@........",
                ".........",
                "..#####..",
                "..#####..",
                "..#####..",
                "..#####..",
                "..#####..",
                ".........",
                ".........",
            ),
            Cube(25) to listOf(
                "@........",
                ".........",
                "..#####..",
                "..#####..",
                "..#####..",
                "..#####..",
                "..#####..",
                ".........",
                ".........",
            ),
            Cube(30) to listOf(
                "@........",
                ".#######.",
                ".#######.",
                ".#######.",
                ".#######.",
                ".#######.",
                ".#######.",
                ".#######.",
                ".........",
            ),
        )
        val expected = table.map { (_, covered) -> covered }

        // When
        val actual = table.map { (shape, _) -> Area.aimedAt(shape, caster, aim).drawnOn(field, caster) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube aimed at its casters own square is centred on the caster`() {
        // Given
        val field = GridSize(7, 7)
        val caster = Square(3, 3)
        val expected = listOf(
            ".......",
            ".#####.",
            ".#####.",
            ".#####.",
            ".#####.",
            ".#####.",
            ".......",
        )

        // When
        val actual = Area.aimedAt(Cube(20), caster, caster).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    // Thunderwave.
    @Test
    fun `a cube from its caster sits just past the caster`() {
        // Given
        val field = GridSize(7, 5)
        val caster = Square(1, 2)
        val expected = listOf(
            ".......",
            "..###..",
            ".@###..",
            "..###..",
            ".......",
        )

        // When
        val actual = Area.fromSelf(Cube(15), caster, Direction.East).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube from its caster is pushed out one square for each 10 feet of its side`() {
        // Given: the caster stands on the west edge and aims east. Only a cube of 15 or 25 feet leaves its caster out
        val field = GridSize(10, 9)
        val caster = Square(0, 4)
        val table = listOf(
            Cube(5) to listOf(
                "..........",
                "..........",
                "..........",
                "###.......",
                "###.......",
                "###.......",
                "..........",
                "..........",
                "..........",
            ),
            Cube(10) to listOf(
                "..........",
                "..........",
                "..........",
                "###.......",
                "###.......",
                "###.......",
                "..........",
                "..........",
                "..........",
            ),
            Cube(15) to listOf(
                "..........",
                "..........",
                "..........",
                ".###......",
                "@###......",
                ".###......",
                "..........",
                "..........",
                "..........",
            ),
            Cube(20) to listOf(
                "..........",
                "..........",
                "#####.....",
                "#####.....",
                "#####.....",
                "#####.....",
                "#####.....",
                "..........",
                "..........",
            ),
            Cube(25) to listOf(
                "..........",
                "..........",
                ".#####....",
                ".#####....",
                "@#####....",
                ".#####....",
                ".#####....",
                "..........",
                "..........",
            ),
            Cube(30) to listOf(
                "..........",
                "#######...",
                "#######...",
                "#######...",
                "#######...",
                "#######...",
                "#######...",
                "#######...",
                "..........",
            ),
            Cube(40) to listOf(
                "#########.",
                "#########.",
                "#########.",
                "#########.",
                "#########.",
                "#########.",
                "#########.",
                "#########.",
                "#########.",
            ),
        )
        val expected = table.map { (_, covered) -> covered }

        // When
        val actual = table.map { (shape, _) -> Area.fromSelf(shape, caster, Direction.East).drawnOn(field, caster) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube from its caster lies the way the caster aims it`() {
        // Given
        val field = GridSize(9, 9)
        val caster = Square(4, 4)
        val table = listOf(
            Direction.North to listOf(
                ".........",
                "...###...",
                "...###...",
                "...###...",
                "....@....",
                ".........",
                ".........",
                ".........",
                ".........",
            ),
            Direction.NorthEast to listOf(
                ".........",
                ".....###.",
                ".....###.",
                ".....###.",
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
                ".....###.",
                "....@###.",
                ".....###.",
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
                ".....###.",
                ".....###.",
                ".....###.",
                ".........",
            ),
            Direction.South to listOf(
                ".........",
                ".........",
                ".........",
                ".........",
                "....@....",
                "...###...",
                "...###...",
                "...###...",
                ".........",
            ),
            Direction.SouthWest to listOf(
                ".........",
                ".........",
                ".........",
                ".........",
                "....@....",
                ".###.....",
                ".###.....",
                ".###.....",
                ".........",
            ),
            Direction.West to listOf(
                ".........",
                ".........",
                ".........",
                ".###.....",
                ".###@....",
                ".###.....",
                ".........",
                ".........",
                ".........",
            ),
            Direction.NorthWest to listOf(
                ".........",
                ".###.....",
                ".###.....",
                ".###.....",
                "....@....",
                ".........",
                ".........",
                ".........",
                ".........",
            ),
        )
        val expected = table.map { (_, covered) -> covered }

        // When
        val actual = table.map { (toward, _) -> Area.fromSelf(Cube(15), caster, toward).drawnOn(field, caster) }

        // Then
        assertEquals(expected, actual)
    }

    // Its middle is three squares north-west of the caster, off the map, and it reaches back over the caster.
    @Test
    fun `a cube pushed past the edge of the map covers the squares it still reaches`() {
        // Given
        val field = GridSize(6, 6)
        val caster = Square(1, 1)
        val expected = listOf(
            "##....",
            "##....",
            "......",
            "......",
            "......",
            "......",
        )

        // When
        val actual = Area.fromSelf(Cube(30), caster, Direction.NorthWest).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }
}
