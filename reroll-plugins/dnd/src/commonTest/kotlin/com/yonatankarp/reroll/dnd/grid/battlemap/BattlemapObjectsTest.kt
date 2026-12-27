package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding
import com.yonatankarp.reroll.dnd.grid.built
import com.yonatankarp.reroll.dnd.grid.findings
import com.yonatankarp.reroll.dnd.grid.marksOf
import kotlin.test.Test
import kotlin.test.assertEquals

// Objects on a room of 6 by 4 with a wall on 5,0, the party starting on 0,0 and the monsters on 5,3.

private val THE_ROOM = listOf(
    ".....#",
    "......",
    "......",
    "......",
)

private fun anObject(vararg at: Square, id: String = "crate", fills: Boolean = false) =
    MapObject(MapObject.Id(id), at.toSet(), 15, 10, emptySet(), emptySet(), emptySet(), null, fills)

private fun theRoomWith(vararg objects: MapObject) =
    Battlemap.of(6, 4, marksOf(THE_ROOM), listOf(Square(0, 0)), listOf(Square(5, 3)), objects = objects.toList())

class BattlemapObjectsTest {
    @Test
    fun `objects of up to a 2 by 2 block on open squares are read`() {
        // Given
        val expected = emptyList<Finding>()

        // When
        val actual = theRoomWith(anObject(Square(2, 1), Square(3, 1), Square(2, 2), Square(3, 2)), anObject(Square(0, 3), id = "barrel"))
            .findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two objects of one id are refused`() {
        // Given
        val expected = listOf<Finding>(Finding.ObjectIdTwice(MapObject.Id("crate")))

        // When
        val actual = theRoomWith(anObject(Square(2, 1)), anObject(Square(3, 1))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object in a wall or off the map is refused on each such square`() {
        // Given
        val crate = MapObject.Id("crate")
        val expected = listOf<Finding>(Finding.ObjectNotOpen(crate, Square(5, 0)), Finding.ObjectNotOpen(crate, Square(6, 0)))

        // When
        val actual = theRoomWith(anObject(Square(5, 0), Square(6, 0))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object three squares across is bigger than large and refused`() {
        // Given
        val expected = listOf<Finding>(Finding.ObjectTooBig(MapObject.Id("crate")))

        // When
        val actual = theRoomWith(anObject(Square(1, 1), Square(3, 1))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object three squares down is bigger than large and refused`() {
        // Given
        val expected = listOf<Finding>(Finding.ObjectTooBig(MapObject.Id("crate")))

        // When
        val actual = theRoomWith(anObject(Square(1, 0), Square(1, 2))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object on a square another object stands on is refused`() {
        // Given
        val expected = listOf<Finding>(Finding.ObjectsOverlap(MapObject.Id("barrel")))

        // When
        val actual = theRoomWith(anObject(Square(2, 1)), anObject(Square(2, 1), Square(3, 1), id = "barrel")).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object that fills a start square is refused`() {
        // Given
        val expected = listOf<Finding>(Finding.ObjectOnStart(MapObject.Id("crate"), Square(5, 3)))

        // When
        val actual = theRoomWith(anObject(Square(5, 3), fills = true)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object standing on a start square without filling it is read`() {
        // Given
        val expected = emptyList<Finding>()

        // When
        val actual = theRoomWith(anObject(Square(5, 3))).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the squares a barricade fills are walls on the map`() {
        // Given
        val expected = setOf(Square(5, 0), Square(2, 1), Square(2, 2))

        // When
        val actual = theRoomWith(anObject(Square(2, 1), Square(2, 2), fills = true)).built().terrain.walls.squares

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the squares an object stands on without filling them stay open`() {
        // Given
        val expected = setOf(Square(5, 0))

        // When
        val actual = theRoomWith(anObject(Square(2, 1))).built().terrain.walls.squares

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barricade across the only way is no bar to reaching the monsters, since it can be broken`() {
        // Given
        val corridor = listOf(
            "..#...",
            "..#...",
            "..#...",
            "......",
        )
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(
            6, 4, marksOf(corridor), listOf(Square(0, 0)), listOf(Square(5, 3)),
            objects = listOf(anObject(Square(2, 3), fills = true)),
        ).findings()

        // Then
        assertEquals(expected, actual)
    }
}
