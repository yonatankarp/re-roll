package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Push: a target still up is pushed 10 feet straight away from the attacker, spending none of its movement, stopping
// before the grid's edge, a wall, a living creature's square or a slip between two walls. The fighter mastering a
// warhammer, and a goblin warrior, on open ground of 30 by 30 unless the test draws walls.

private val PLAYER = ActorId.PLAYER
private val NOTHING = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

/** The goblin pushed through [squares], from its own to the last. */
private fun pushedAlong(vararg squares: Square) =
    listOf(Occurrence.Own(DndEvent.Moved(GOBLIN, squares.last(), 0, squares.toList()))) to emptyList<Next<DndFrame, DndResume>>()

private fun aWarhammerHit(
    fighterAt: Square,
    goblinAt: Square,
    goblin: Actor = aGoblin(),
    vararg others: Pair<Actor, Square>,
) =
    anArena(theFighterMastering("warhammer") to fighterAt, goblin to goblinAt, *others)
        .masteryOfTheHit(swinging("warhammer"), 7)

class PushTest {
    @Test
    fun `the warhammer pushes the goblin 10 feet away`() {
        // Given
        val expected = pushedAlong(Square(5, 4), Square(5, 3), Square(5, 2))

        // When
        val actual = aWarhammerHit(Square(5, 5), Square(5, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the fighter diagonally is pushed diagonally`() {
        // Given
        val expected = pushedAlong(Square(6, 4), Square(7, 3), Square(8, 2))

        // When
        val actual = aWarhammerHit(Square(5, 5), Square(6, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 5 feet from the edge is pushed only to it`() {
        // Given
        val expected = pushedAlong(Square(5, 1), Square(5, 0))

        // When
        val actual = aWarhammerHit(Square(5, 2), Square(5, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at the edge is not pushed`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aWarhammerHit(Square(5, 1), Square(5, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin dropped by the hit is not pushed`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aWarhammerHit(Square(5, 5), Square(5, 4), aGoblin(hp = 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another goblin behind stops the push short`() {
        // Given
        val expected = pushedAlong(Square(5, 4), Square(5, 3))

        // When
        val actual = aWarhammerHit(Square(5, 5), Square(5, 4), aGoblin(), aGoblin(GOBLIN_2) to Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin behind is pushed past`() {
        // Given
        val expected = pushedAlong(Square(5, 4), Square(5, 3), Square(5, 2))

        // When
        val actual = aWarhammerHit(Square(5, 5), Square(5, 4), aGoblin(), aGoblin(GOBLIN_2, hp = 0) to Square(5, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall behind stops the push short`() {
        // Given
        val wall = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(5, 2)))
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 5), aGoblin() to Square(5, 4), terrain = wall)
        val expected = pushedAlong(Square(5, 4), Square(5, 3))

        // When
        val actual = fight.masteryOfTheHit(swinging("warhammer"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two walls meeting at a corner stop a diagonal push`() {
        // Given
        val corner = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(7, 4), Square(6, 3)))
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 5), aGoblin() to Square(6, 4), terrain = corner)
        val expected = NOTHING

        // When
        val actual = fight.masteryOfTheHit(swinging("warhammer"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no square is not pushed`() {
        // Given
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 5), aGoblin() to Square(5, 4)).withoutSquare(GOBLIN)
        val expected = NOTHING

        // When
        val actual = fight.masteryOfTheHit(swinging("warhammer"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with no square pushes nothing`() {
        // Given
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 5), aGoblin() to Square(5, 4)).withoutSquare(PLAYER)
        val expected = NOTHING

        // When
        val actual = fight.masteryOfTheHit(swinging("warhammer"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heavy crossbow pushes from afar`() {
        // Given
        val fight = anArena(theFighterMastering("heavy-crossbow") to Square(5, 9), aGoblin() to Square(5, 4))
        val expected = pushedAlong(Square(5, 4), Square(5, 3), Square(5, 2))

        // When
        val actual = fight.masteryOfTheHit(swinging("heavy-crossbow"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 5 feet from the grid's far edge is pushed only to it`() {
        // Given
        val expected = pushedAlong(Square(28, 5), Square(29, 5))

        // When
        val actual = aWarhammerHit(Square(27, 5), Square(28, 5))

        // Then
        assertEquals(expected, actual)
    }
}
