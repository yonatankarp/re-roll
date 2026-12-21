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
    // A fireball.
    @Test
    fun `a sphere covers every square within its radius of the square aimed at`() {
        // Given
        val field = GridSize(13, 9)
        val caster = Square(1, 4)
        val aim = Square(8, 4)
        val expected = listOf(
            "....#########",
            "....#########",
            "....#########",
            "....#########",
            ".@..#########",
            "....#########",
            "....#########",
            "....#########",
            "....#########",
        )

        // When
        val actual = Area.aimedAt(Sphere(20), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 5-foot sphere covers the square aimed at and the eight around it`() {
        // Given
        val field = GridSize(7, 5)
        val caster = Square(1, 2)
        val aim = Square(4, 2)
        val expected = listOf(
            ".......",
            "...###.",
            ".@.###.",
            "...###.",
            ".......",
        )

        // When
        val actual = Area.aimedAt(Sphere(5), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere aimed at its casters own square is centred on the caster`() {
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
        val actual = Area.aimedAt(Sphere(10), caster, caster).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere from its caster is centred on the square beside the caster`() {
        // Given
        val field = GridSize(7, 7)
        val caster = Square(2, 2)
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
        val actual = Area.fromSelf(Sphere(10), caster, Direction.SouthEast).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }
}
