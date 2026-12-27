package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A walk keeps the squares it goes through, in order, from the one the walker stood on to the one it ends on, as the
// way the walk was found takes them.

private val PLAYER = ActorId.PLAYER

/** A corridor 7 squares long between two walls, with room above and below it. */
private val A_CORRIDOR = terrainOf(
    listOf(
        ".......",
        "#######",
        ".......",
        "#######",
        ".......",
    ),
)

/** A wall two squares long down from the top, which a walk from one side of it to the other goes round below. */
private val A_WALL_TO_GO_ROUND = terrainOf(
    listOf(
        ".#.",
        ".#.",
        "...",
        "...",
        "...",
    ),
)

/** The paths of the moves [first] played out on [this] fight made, each with whose move it was. */
private fun DndState.pathsWalked(first: DndFrame): List<Pair<ActorId, List<Square>>> =
    played(first).events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
        .filterIsInstance<DndEvent.Moved>().map { it.actor to it.path }

class MovePathTest {
    @Test
    fun `the fighter walking down a corridor goes through every square of it in order`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(0, 2), aGoblin() to Square(6, 4), terrain = A_CORRIDOR)
        val expected = listOf(PLAYER to (0..6).map { Square(it, 2) })

        // When
        val actual = fight.pathsWalked(DndFrame.Move(PLAYER, Square(6, 2)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter walking to the far side of a wall goes round it`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(0, 0), aGoblin() to Square(2, 4), terrain = A_WALL_TO_GO_ROUND)
        val expected = listOf(PLAYER to listOf(Square(0, 0), Square(0, 1), Square(1, 2), Square(2, 1), Square(2, 0)))

        // When
        val actual = fight.pathsWalked(DndFrame.Move(PLAYER, Square(2, 0)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin walking to the far side of a wall goes round it too`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(0, 4), aGoblin() to Square(2, 0), terrain = A_WALL_TO_GO_ROUND)
        val expected = listOf(GOBLIN to listOf(Square(2, 0), Square(2, 1), Square(1, 2), Square(0, 1), Square(0, 0)))

        // When
        val actual = fight.pathsWalked(DndFrame.Move(GOBLIN, Square(0, 0)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move's path keeps its squares when the list it was given changes`() {
        // Given
        val given = mutableListOf(Square(5, 5), Square(5, 6))
        val moved = DndEvent.Moved(PLAYER, Square(5, 6), 5, given)
        val expected = listOf(Square(5, 5), Square(5, 6))

        // When
        given += Square(5, 7)
        val actual = moved.path

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move's path cannot end anywhere but where it moved to`() {
        // Given
        val expected = "A move's path runs from where it stood to Square(x=5, y=7), not [Square(x=5, y=5), Square(x=5, y=6)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            DndEvent.Moved(PLAYER, Square(5, 7), 10, listOf(Square(5, 5), Square(5, 6)))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move's path cannot be the one square it ends on`() {
        // Given
        val expected = "A move's path runs from where it stood to Square(x=5, y=6), not [Square(x=5, y=6)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.Moved(PLAYER, Square(5, 6), 5, listOf(Square(5, 6))) }.message

        // Then
        assertEquals(expected, actual)
    }
}
