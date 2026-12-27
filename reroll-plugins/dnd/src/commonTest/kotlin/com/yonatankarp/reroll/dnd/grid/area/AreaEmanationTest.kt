package com.yonatankarp.reroll.dnd.grid.area

import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Emanation
import com.yonatankarp.reroll.dnd.grid.drawnOn
import kotlin.test.Test
import kotlin.test.assertEquals

// Each field is drawn with # on the squares the area covers and @ on its caster where the area leaves the caster out.
class AreaEmanationTest {
    // Spirit guardians: the far corners are under half within 15 feet of the caster's square, so left out.
    @Test
    fun `an emanation covers every square at least half within its radius of its caster`() {
        // Given
        val field = GridSize(9, 9)
        val caster = Square(4, 4)
        val expected = listOf(
            ".........",
            "..#####..",
            ".#######.",
            ".#######.",
            ".#######.",
            ".#######.",
            ".#######.",
            "..#####..",
            ".........",
        )

        // When
        val actual = Area.fromSelf(Emanation(15), caster, Direction.North).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    // A diagonal neighbour is over three quarters within 5 feet of the caster's square.
    @Test
    fun `a 5-foot emanation covers its caster and the eight squares around`() {
        // Given
        val field = GridSize(5, 5)
        val caster = Square(2, 2)
        val expected = listOf(
            ".....",
            ".###.",
            ".###.",
            ".###.",
            ".....",
        )

        // When
        val actual = Area.fromSelf(Emanation(5), caster, Direction.East).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an emanation aimed at a far square stays around its caster`() {
        // Given
        val field = GridSize(9, 7)
        val caster = Square(2, 3)
        val aim = Square(7, 1)
        val expected = listOf(
            ".........",
            ".###.....",
            "#####....",
            "#####....",
            "#####....",
            ".###.....",
            ".........",
        )

        // When
        val actual = Area.aimedAt(Emanation(10), caster, aim).drawnOn(field, caster)

        // Then
        assertEquals(expected, actual)
    }
}
