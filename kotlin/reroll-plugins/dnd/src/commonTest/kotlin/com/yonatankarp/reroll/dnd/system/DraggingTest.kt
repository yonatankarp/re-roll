package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A grappler walking out of reach of what it holds drags it along at double the cost, and walks farther only by
// letting go. The fighter (speed 30) on 5,5 holding a goblin warrior on 5,4, on open ground of 30 by 30.

private val PLAYER = ActorId.PLAYER

private val DRAGGED_TWO_SQUARES = aWalk(20, Square(4, 6), Square(5, 7), dragged = listOf(draggedTo(GOBLIN, 4, 6)))

class DraggingTest {
    @Test
    fun `the fighter stepping back drags the goblin onto the square it left`() {
        // Given
        val fight = theFighterHolding()
        val expected = aWalk(10, Square(5, 6), dragged = listOf(draggedTo(GOBLIN, 5, 5)))

        // When
        val actual = fight.walkTo(Square(5, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter walking two squares off drags the goblin onto the last square it crossed`() {
        // Given
        val fight = theFighterHolding()
        val expected = aWalk(20, Square(4, 6), Square(5, 7), dragged = listOf(draggedTo(GOBLIN, 4, 6)))

        // When
        val actual = fight.walkTo(Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a drag spends its 15 feet of movement at double the cost by its own way`() {
        // Given
        val fight = theFighterHolding()
        val expected = aWalk(30, Square(4, 6), Square(4, 7), Square(5, 8), dragged = listOf(draggedTo(GOBLIN, 4, 7)))

        // When
        val actual = fight.walkTo(Square(5, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter walking farther than it can drag lets go`() {
        // Given
        val fight = theFighterHolding()
        val expected = aWalk(20, Square(4, 6), Square(3, 7), Square(4, 8), Square(5, 9))

        // When
        val actual = fight.walkTo(Square(5, 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter stepping round the goblin and still beside it drags nothing`() {
        // Given
        val fight = theFighterHolding()
        val expected = aWalk(5, Square(4, 5))

        // When
        val actual = fight.walkTo(Square(4, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter at two levels of exhaustion drags the goblin only 10 feet`() {
        // Given
        val fight = theFighterHolding(fighter = thePlayer(SRD_FIGHTER, exhaustion = 2))
        val expected = aWalk(15, Square(4, 6), Square(4, 7), Square(5, 8))

        // When
        val actual = fight.walkTo(Square(5, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that moved 10 feet already drags the goblin only 10 feet`() {
        // Given
        val fight = theFighterHolding().standing(PLAYER, Square(5, 5), moved = 10)
        val expected = aWalk(15, Square(4, 6), Square(4, 7), Square(5, 8))

        // When
        val actual = fight.walkTo(Square(5, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with 5 feet left can't drag, so it steps off letting go`() {
        // Given
        val fight = theFighterHolding().standing(PLAYER, Square(5, 5), moved = 25)
        val expected = aWalk(5, Square(5, 6))

        // When
        val actual = fight.walkTo(Square(5, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone fighter crawls dragging the goblin at three times the cost`() {
        // Given
        val fight = theFighterHolding(fighter = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Prone, by = GOBLIN))))
        val expected = aWalk(15, Square(5, 6), dragged = listOf(draggedTo(GOBLIN, 5, 5)))

        // When
        val actual = fight.walkTo(Square(5, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that dashed drags the goblin across 60 feet of its movement at most`() {
        // Given
        val fight = theFighterHolding(fighter = thePlayer(SRD_FIGHTER, effects = listOf(tookThe(Tactic.Dash, by = PLAYER))))
        val expected = 60

        // When
        val actual = fight.actors.getValue(PLAYER).squaresToMove(fight, SRD_RULEBOOK)
            .filter { it.dragged.isNotEmpty() }
            .maxOf { it.reach.feet }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin another creature holds stays behind`() {
        // Given
        val fight = theFighterHolding(goblin = aGoblin(effects = listOf(grappledBy(ALLY))))
        val expected = aWalk(10, Square(4, 6), Square(5, 7))

        // When
        val actual = fight.walkTo(Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin still held stays behind`() {
        // Given
        val fight = theFighterHolding(goblin = aGoblin(effects = listOf(grappledBy(PLAYER)), hp = 0))
        val expected = aWalk(10, Square(4, 6), Square(5, 7))

        // When
        val actual = fight.walkTo(Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin drags along the dying fighter it holds`() {
        // Given
        val held = thePlayer(SRD_FIGHTER, hp = 0, effects = listOf(grappledBy(GOBLIN)))
        val fight = anArena(aGoblin() to Square(5, 4), held to Square(5, 5))
        val expected = aWalk(20, Square(4, 3), Square(5, 2), dragged = listOf(draggedTo(PLAYER, 4, 3)))

        // When
        val actual = fight.walkTo(Square(5, 2), GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the fighter holds first of three grapples is dragged`() {
        // Given
        val fight = theFighterHolding(goblin = aGoblinHeldBy(listOf(PLAYER, ALLY, GOBLIN_2)))
        val expected = DRAGGED_TWO_SQUARES

        // When
        val actual = fight.walkTo(Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the fighter holds second of three grapples is dragged`() {
        // Given
        val fight = theFighterHolding(goblin = aGoblinHeldBy(listOf(ALLY, PLAYER, GOBLIN_2)))
        val expected = DRAGGED_TWO_SQUARES

        // When
        val actual = fight.walkTo(Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the fighter holds last of three grapples is dragged`() {
        // Given
        val fight = theFighterHolding(goblin = aGoblinHeldBy(listOf(ALLY, GOBLIN_2, PLAYER)))
        val expected = DRAGGED_TWO_SQUARES

        // When
        val actual = fight.walkTo(Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }
}
