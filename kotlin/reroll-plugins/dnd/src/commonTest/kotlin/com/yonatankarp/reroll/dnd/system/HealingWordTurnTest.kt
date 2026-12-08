package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether the cleric's turn goes on once it has acted, with nowhere left to move: Healing Word, cast with the Bonus
// Action, keeps it open while a slot may still be spent this turn. The cleric on 5,5 having moved its 30 feet, its ally
// on 6,5, a goblin warrior on 5,4.

private val PLAYER = ActorId.PLAYER
private val THE_TURN_PASSES = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

private fun theClericHavingActed(cleric: Actor) =
    anArena(cleric to Square(5, 5), anAlly() to Square(6, 5), aGoblin() to Square(5, 4)).havingMoved(30)

private fun Actor.withTheTurnsSlotSpent() = copy(usedThisTurn = listOf(Actor.TurnMark.of("slotSpent")))

class HealingWordTurnTest {
    @Test
    fun `with its action spent and its bonus action and a slot left the cleric's turn goes on`() {
        // Given
        val fight = theClericHavingActed(aCleric(1).copy(budget = ACTION_SPENT))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.running(DndFrame.AfterAction(PLAYER), rules = ARENA_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with this turn's slot already spent the cleric's turn ends`() {
        // Given
        val fight = theClericHavingActed(aCleric(1).copy(budget = ACTION_SPENT).withTheTurnsSlotSpent())
        val expected = THE_TURN_PASSES

        // When
        val actual = fight.running(DndFrame.AfterAction(PLAYER), rules = ARENA_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no slot left the cleric's turn ends`() {
        // Given
        val fight = theClericHavingActed(aCleric(1, slotsSpent(1 to 2)).copy(budget = ACTION_SPENT))
        val expected = THE_TURN_PASSES

        // When
        val actual = fight.running(DndFrame.AfterAction(PLAYER), rules = ARENA_RULES).events

        // Then
        assertEquals(expected, actual)
    }
}
