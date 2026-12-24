package com.yonatankarp.reroll.dnd.encounter

import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.marksOf
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

// A monster that gives up once so many of the objects on its map are destroyed, and an encounter that writes it so.

private val GOBLIN = requireNotNull(ContentId.parse("srd52:monster/goblin-warrior"))
private val NORTH = MapObject.Id("line-north")
private val EAST = MapObject.Id("line-east")
private val WEST = MapObject.Id("line-west")

private fun aLine(id: MapObject.Id, at: Square) = MapObject(id, setOf(at), 14, 40, emptySet(), emptySet(), emptySet(), null, false)

/** The road with the party's start at 2,4, the monsters' at 9,4 and 9,6, and power lines north on 5,2 and east on 7,4. */
private val THE_ROAD_WITH_LINES = when (
    val result = Battlemap.of(
        ROAD.first().length, ROAD.size, marksOf(ROAD), listOf(Square(2, 4)), listOf(Square(9, 4), Square(9, 6)), null,
        listOf(aLine(NORTH, Square(5, 2)), aLine(EAST, Square(7, 4))),
    )
) {
    is Battlemap.Result.Built -> result.battlemap
    is Battlemap.Result.Refused -> error("The road with lines is refused: ${result.findings}")
}

private fun findingsOf(surrenders: Break, map: Battlemap? = THE_ROAD_WITH_LINES, flees: Break? = null) =
    when (val result = DndEncounter.of(Encounter.Id("lines"), listOf(DndEncounter.Fielded(GOBLIN, 2, flees = flees, surrenders = surrenders)), map, null)) {
        is DndEncounter.Result.Built -> emptyList()
        is DndEncounter.Result.Refused -> result.findings
    }

class DestroyedBreakTest {
    @Test
    fun `a break on objects of the map is fought`() {
        // Given
        val expected = emptyList<DndEncounter.Finding>()

        // When
        val actual = findingsOf(Break.Destroyed(listOf(NORTH, EAST), count = 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break on an object the map does not have is refused, the object named once`() {
        // Given
        val expected = listOf(DndEncounter.Finding.DestroyedBeyondMap(WEST))

        // When
        val actual = findingsOf(Break.Destroyed(listOf(NORTH, WEST)), flees = Break.Destroyed(listOf(WEST)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break on an object is refused in an encounter with no map`() {
        // Given
        val expected = listOf(DndEncounter.Finding.DestroyedBeyondMap(NORTH))

        // When
        val actual = findingsOf(Break.Destroyed(listOf(NORTH)), map = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break waits on no more objects than it lists`() {
        // Given
        val expected = "A monster breaks once 1 to 2 objects are destroyed, not 3"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Break.Destroyed(listOf(NORTH, EAST), count = 3) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break waits on at least one object destroyed`() {
        // Given
        val expected = "A monster breaks once 1 to 2 objects are destroyed, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Break.Destroyed(listOf(NORTH, EAST), count = 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break names each object once`() {
        // Given
        val expected = "A break names each object once"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Break.Destroyed(listOf(NORTH, NORTH)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break names some object`() {
        // Given
        val expected = "A monster breaks once some object is destroyed"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Break.Destroyed(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `breaks on the same objects waiting on different counts are told apart`() {
        // Given
        val onOne = Break.Destroyed(listOf(NORTH, EAST), count = 1)
        val expected = Break.Destroyed(listOf(NORTH, EAST), count = 2)

        // When
        val actual = onOne

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a break keeps its own copy of the objects it lists`() {
        // Given
        val listed = mutableListOf(NORTH, EAST)
        val destroyed = Break.Destroyed(listed)
        val expected = listOf(NORTH, EAST)

        // When
        listed.clear()
        val actual = destroyed.objects

        // Then
        assertEquals(expected, actual)
    }
}
