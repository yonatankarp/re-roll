package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.built
import com.yonatankarp.reroll.dnd.grid.marksOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A door on 2,1 of a room of 4 by 3, the party starting on 0,0 and the monsters on 3,2.

private val THE_ROOM = listOf(
    "....",
    "....",
    "....",
)

private fun aDoor(standing: MapObject.Door, fills: Boolean = true, forceDc: Dc? = null) = MapObject(
    MapObject.Id("door"), setOf(Square(2, 1)), 15, 18, emptySet(), emptySet(), emptySet(), null, fills,
    door = standing, forceDc = forceDc,
)

private fun theRoomWalls(door: MapObject): Set<Square> =
    Battlemap.of(4, 3, marksOf(THE_ROOM), listOf(Square(0, 0)), listOf(Square(3, 2)), objects = listOf(door))
        .built().terrain.walls.squares

class BattlemapDoorTest {
    @Test
    fun `a shut door walls its square`() {
        // Given
        val expected = setOf(Square(2, 1))

        // When
        val actual = theRoomWalls(aDoor(MapObject.Door.Closed))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door that starts open is no wall`() {
        // Given
        val expected = emptySet<Square>()

        // When
        val actual = theRoomWalls(aDoor(MapObject.Door.Open))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door fills its squares`() {
        // Given
        val expected = "A door fills its squares"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aDoor(MapObject.Door.Closed, fills = false) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only a door is forced`() {
        // Given
        val expected = "Only a door is forced"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            MapObject(MapObject.Id("crate"), setOf(Square(2, 1)), 15, 10, emptySet(), emptySet(), emptySet(), null, true, forceDc = Dc.of(15))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
