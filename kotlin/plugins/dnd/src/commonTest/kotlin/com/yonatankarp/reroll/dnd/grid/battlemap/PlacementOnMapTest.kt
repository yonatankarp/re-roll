package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.ROADSIDE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.actors
import com.yonatankarp.reroll.dnd.grid.byName
import com.yonatankarp.reroll.dnd.grid.gridOf
import com.yonatankarp.reroll.dnd.grid.startsOn
import com.yonatankarp.reroll.dnd.grid.takenOn
import kotlin.test.Test
import kotlin.test.assertEquals

// A map is drawn with 1 to 9 on the start squares in order, # on a wall and o on a creature placed before: both are
// taken. The creatures placed are p1, p2 and so on, or e1, e2 and so on for monsters placed after the party.
class PlacementOnMapTest {
    @Test
    fun `four creatures take the four start squares listed for them on the road`() {
        // Given
        val map = ROADSIDE
        val expected = mapOf("p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 4), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one creature takes the first start square`() {
        // Given
        val map = ROADSIDE
        val expected = mapOf("p1" to Square(2, 4))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 1), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fifth creature takes the open square nearest the last start listed`() {
        // Given
        val map = ROADSIDE
        val expected = mapOf(
            "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
            "p5" to Square(3, 4),
        )

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 5), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `seven creatures on four starts gather round the last start`() {
        // Given
        val map = ROADSIDE
        val expected = mapOf(
            "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
            "p5" to Square(3, 4), "p6" to Square(3, 6), "p7" to Square(4, 4),
        )

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 7), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fourteen creatures spread out from the last start nearest first`() {
        // Given
        val map = ROADSIDE
        val expected = mapOf(
            "p1" to Square(2, 4), "p2" to Square(2, 5), "p3" to Square(2, 6), "p4" to Square(3, 5),
            "p5" to Square(3, 4), "p6" to Square(3, 6), "p7" to Square(4, 4), "p8" to Square(4, 5),
            "p9" to Square(4, 6), "p10" to Square(1, 3), "p11" to Square(1, 4), "p12" to Square(1, 5),
            "p13" to Square(2, 3), "p14" to Square(3, 3),
        )

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 14), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature too many crosses a wall to the nearest open square`() {
        // Given
        val map = listOf(
            "1#.",
            "###",
        )
        val expected = mapOf("p1" to Square(0, 0), "p2" to Square(2, 0))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 2), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with no open square left is not placed`() {
        // Given
        val map = listOf(
            "1.#",
            "###",
        )
        val expected = mapOf("p1" to Square(0, 0), "p2" to Square(1, 0))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 3), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures with no start listed gather round the top left corner`() {
        // Given
        val map = listOf(
            "...",
            "...",
        )
        val expected = mapOf("p1" to Square(0, 0), "p2" to Square(0, 1), "p3" to Square(1, 0))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 3), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one creature with no start listed stands in the top left corner`() {
        // Given
        val map = listOf(
            "...",
            "...",
        )
        val expected = mapOf("p1" to Square(0, 0))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 1), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures with no start listed stand nearest a walled top left corner`() {
        // Given
        val map = listOf(
            "#..",
            "...",
        )
        val expected = mapOf("p1" to Square(0, 1), "p2" to Square(1, 0))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 2), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one open square holds one creature of three`() {
        // Given
        val map = listOf(
            "#.#",
            "###",
        )
        val expected = mapOf("p1" to Square(1, 0))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 3), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures too many gather round the second start when it is listed last`() {
        // Given
        val map = listOf(
            "1.2",
            "...",
        )
        val expected = mapOf("p1" to Square(0, 0), "p2" to Square(2, 0), "p3" to Square(1, 0), "p4" to Square(1, 1))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 4), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `starts are taken in the order they are numbered and not the order they are drawn`() {
        // Given
        val map = listOf(
            "2.1",
            "...",
        )
        val expected = mapOf("p1" to Square(2, 0), "p2" to Square(0, 0), "p3" to Square(0, 1), "p4" to Square(1, 0))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 4), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three creatures too many gather round the third start`() {
        // Given
        val map = listOf(
            "1..",
            "..2",
            "3..",
        )
        val expected = mapOf(
            "p1" to Square(0, 0), "p2" to Square(2, 1), "p3" to Square(0, 2), "p4" to Square(0, 1),
            "p5" to Square(1, 1), "p6" to Square(1, 2),
        )

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 6), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party of three with one start fills the squares around it`() {
        // Given
        val map = listOf(
            "1.",
            "..",
        )
        val expected = mapOf("p1" to Square(0, 0), "p2" to Square(0, 1), "p3" to Square(1, 0))

        // When
        val actual = Placement.onMap(gridOf(map), actors("p", 3), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster takes its start across a wall from the party`() {
        // Given
        val map = listOf(
            "o#1",
            "###",
        )
        val expected = mapOf("e1" to Square(2, 0))

        // When
        val actual = Placement.onMap(gridOf(map), actors("e", 1), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `monsters are not placed where the party left no square`() {
        // Given
        val map = listOf(
            "o#o",
            "###",
        )
        val expected = emptyMap<String, Square>()

        // When
        val actual = Placement.onMap(gridOf(map), actors("e", 2), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second monster stands beside the first under the party`() {
        // Given
        val map = listOf(
            "oo",
            "1.",
        )
        val expected = mapOf("e1" to Square(0, 1), "e2" to Square(1, 1))

        // When
        val actual = Placement.onMap(gridOf(map), actors("e", 2), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `monsters with no start listed take the squares the party left nearest the corner`() {
        // Given
        val map = listOf(
            "oo.",
            "o..",
        )
        val expected = mapOf("e1" to Square(1, 1), "e2" to Square(2, 0))

        // When
        val actual = Placement.onMap(gridOf(map), actors("e", 2), startsOn(map), takenOn(map)).byName()

        // Then
        assertEquals(expected, actual)
    }
}
