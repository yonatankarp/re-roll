package com.yonatankarp.reroll.dnd.grid.area

import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Sphere
import com.yonatankarp.reroll.dnd.grid.drawnOn
import kotlin.test.Test
import kotlin.test.assertEquals

// Each field is drawn with # on the squares the area covers and @ on its caster where the area leaves the caster out.
class AreaSphereTest {
    // A fireball: 40 feet across, round the corner south-east of the square aimed at, so 8 squares each way less the
    // corners it covers under half of.
    @Test
    fun `a sphere covers every square at least half within its radius of the corner it is centred on`() {
        // Given
        val field = GridSize(13, 9)
        val caster = Square(1, 4)
        val aim = Square(8, 4)
        val expected = listOf(
            ".............",
            ".......####..",
            "......######.",
            ".....########",
            ".@...########",
            ".....########",
            ".....########",
            "......######.",
            ".......####..",
        )

        // When
        val actual = Area.aimedAt(Sphere(20), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    // A 60-foot sphere round the corner at 20.5, 20.5 (in squares): the square 11 west and 3 north of the one aimed at
    // lies about 47% inside the circle (the circle's area over the square, integrated), so it is left out, never drawn
    // a hair larger than printed.
    @Test
    fun `a square a little under half inside a sphere is left out`() {
        // Given
        val aim = Square(20, 20)
        val underHalf = Square(9, 17)
        val expected = false

        // When
        val actual = underHalf in Area.aimedAt(Sphere(60), aim, aim)

        // Then
        assertEquals(expected, actual)
    }

    // 10 feet across: each of the four squares round its corner is over three quarters covered.
    @Test
    fun `a 5-foot sphere covers the square aimed at and the three south and east of it`() {
        // Given
        val field = GridSize(7, 5)
        val caster = Square(1, 2)
        val aim = Square(4, 2)
        val expected = listOf(
            ".......",
            ".......",
            ".@..##.",
            "....##.",
            ".......",
        )

        // When
        val actual = Area.aimedAt(Sphere(5), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere aimed at its casters own square is centred on the casters south-east corner`() {
        // Given
        val field = GridSize(7, 7)
        val caster = Square(3, 3)
        val expected = listOf(
            ".......",
            ".......",
            "...##..",
            "..####.",
            "..####.",
            "...##..",
            ".......",
        )

        // When
        val actual = Area.aimedAt(Sphere(10), caster, caster).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere from its caster is centred on the corner south-east of the square beside it, leaving the caster out`() {
        // Given
        val field = GridSize(7, 7)
        val caster = Square(2, 2)
        val expected = listOf(
            ".......",
            ".......",
            "..@##..",
            "..####.",
            "..####.",
            "...##..",
            ".......",
        )

        // When
        val actual = Area.fromSelf(Sphere(10), caster, Direction.SouthEast).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }
}
