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
    fun `a cube of an even number of squares aimed at a square has it as the north-west of its middle four`() {
        // Given
        val field = GridSize(11, 7)
        val caster = Square(1, 3)
        val aim = Square(7, 3)
        val expected = listOf(
            "...........",
            "...........",
            "......####.",
            ".@....####.",
            "......####.",
            "......####.",
            "...........",
        )

        // When
        val actual = Area.aimedAt(Cube(20), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube spans its side in whole squares, an odd number centred on the square aimed at`() {
        // Given: the caster stands in the north-west corner and aims at the middle of the field
        val field = GridSize(9, 9)
        val caster = Square(0, 0)
        val aim = Square(4, 4)
        val table = listOf(
            Cube(5) to listOf(
                "@........",
                ".........",
                ".........",
                ".........",
                "....#....",
                ".........",
                ".........",
                ".........",
                ".........",
            ),
            Cube(10) to listOf(
                "@........",
                ".........",
                ".........",
                ".........",
                "....##...",
                "....##...",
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
                ".........",
                "...####..",
                "...####..",
                "...####..",
                "...####..",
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
                ".........",
                "..######.",
                "..######.",
                "..######.",
                "..######.",
                "..######.",
                "..######.",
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
    fun `a cube aimed at its casters own square has it as the north-west of its middle four`() {
        // Given
        val field = GridSize(7, 7)
        val caster = Square(3, 3)
        val expected = listOf(
            ".......",
            ".......",
            "..####.",
            "..####.",
            "..####.",
            "..####.",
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
    fun `a cube from its caster touches it, centred across the way it is aimed`() {
        // Given: the caster stands on the west edge and aims east
        val field = GridSize(10, 9)
        val caster = Square(0, 4)
        val table = listOf(
            Cube(5) to listOf(
                "..........",
                "..........",
                "..........",
                "..........",
                "@#........",
                "..........",
                "..........",
                "..........",
                "..........",
            ),
            Cube(10) to listOf(
                "..........",
                "..........",
                "..........",
                "..........",
                "@##.......",
                ".##.......",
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
                "..........",
                ".####.....",
                "@####.....",
                ".####.....",
                ".####.....",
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
                "..........",
                ".######...",
                ".######...",
                "@######...",
                ".######...",
                ".######...",
                ".######...",
                "..........",
            ),
            Cube(40) to listOf(
                "..........",
                ".########.",
                ".########.",
                ".########.",
                "@########.",
                ".########.",
                ".########.",
                ".########.",
                ".########.",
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

    // It lies north-west of the caster, all but its corner square off the map.
    @Test
    fun `a cube past the edge of the map covers the squares it still reaches`() {
        // Given
        val field = GridSize(6, 6)
        val caster = Square(1, 1)
        val expected = listOf(
            "#.....",
            ".@....",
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

    // A cube's point of origin lies on one of its faces (SRD 5.2.1 Rules Glossary, Area of Effect); the game takes the
    // caster's own square's corners on the face the cube touches (owner ruling 2026-12-27), one picked for the cast.
    @Test
    fun `a cube from its caster spreads from the corners of the caster's square it touches, two along a side and one on a diagonal`() {
        // Given: the caster on 5,5, whose square runs from 5 to 6 across and down
        val caster = Square(5, 5)
        val table = listOf(
            Direction.North to listOf(5.0 to 5.0, 6.0 to 5.0),
            Direction.NorthEast to listOf(6.0 to 5.0),
        )
        val expected = table.map { (_, points) -> points }

        // When
        val actual = table.map { (toward, _) -> Area.fromSelf(Cube(15), caster, toward).pointsOfOrigin }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube aimed away from its caster spreads from the points of its face toward the caster nearest the caster's corners`() {
        // Given: the caster on 1,3; a cube 10 feet across round 10,1 spans 10 to 12 across and 1 to 3 down, one round
        // 10,3 spans 3 to 5 down
        val caster = Square(1, 3)
        val table = listOf(
            Square(10, 1) to listOf(10.0 to 3.0),
            Square(10, 3) to listOf(10.0 to 3.0, 10.0 to 4.0),
        )
        val expected = table.map { (_, points) -> points }

        // When
        val actual = table.map { (aim, _) -> Area.aimedAt(Cube(10), caster, aim).pointsOfOrigin }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube round its caster's own square spreads from the points of its faces straight across from that square's corners`() {
        // Given: a cube 20 feet across round 5,5 spans 4 to 8 across and down, and the caster's square 5 to 6; the
        // corners in turn (north-west, north-east, south-west, south-east), each to the west, east, north and south face
        val caster = Square(5, 5)
        val expected = listOf(4.0 to 5.0, 8.0 to 5.0, 5.0 to 4.0, 5.0 to 8.0, 6.0 to 4.0, 6.0 to 8.0, 4.0 to 6.0, 8.0 to 6.0)

        // When
        val actual = Area.aimedAt(Cube(20), caster, caster).pointsOfOrigin

        // Then
        assertEquals(expected, actual)
    }
}
