package com.yonatankarp.reroll.dnd.grid.area

import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Ring
import com.yonatankarp.reroll.dnd.grid.drawnOn
import kotlin.test.Test
import kotlin.test.assertEquals

// Each field is drawn with # on the squares the area covers and @ on its caster where the area leaves the caster out.
class AreaRingTest {
    @Test
    fun `a ring covers the squares exactly its radius from the square aimed at`() {
        // Given
        val field = GridSize(11, 7)
        val caster = Square(1, 3)
        val aim = Square(7, 3)
        val expected = listOf(
            "...........",
            ".....#####.",
            ".....#...#.",
            ".@...#...#.",
            ".....#...#.",
            ".....#####.",
            "...........",
        )

        // When
        val actual = Area.aimedAt(Ring(10), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 5-foot ring is the eight squares around the one aimed at`() {
        // Given
        val field = GridSize(7, 5)
        val caster = Square(1, 2)
        val aim = Square(4, 2)
        val expected = listOf(
            ".......",
            "...###.",
            ".@.#.#.",
            "...###.",
            ".......",
        )

        // When
        val actual = Area.aimedAt(Ring(5), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ring aimed at its casters own square surrounds the caster`() {
        // Given
        val field = GridSize(7, 7)
        val caster = Square(3, 3)
        val expected = listOf(
            ".......",
            ".#####.",
            ".#...#.",
            ".#.@.#.",
            ".#...#.",
            ".#####.",
            ".......",
        )

        // When
        val actual = Area.aimedAt(Ring(10), caster, caster).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ring from its caster is centred on the square beside the caster`() {
        // Given
        val field = GridSize(7, 7)
        val caster = Square(4, 3)
        val expected = listOf(
            ".......",
            ".#####.",
            ".#...#.",
            ".#..@#.",
            ".#...#.",
            ".#####.",
            ".......",
        )

        // When
        val actual = Area.fromSelf(Ring(10), caster, Direction.West).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }
}
