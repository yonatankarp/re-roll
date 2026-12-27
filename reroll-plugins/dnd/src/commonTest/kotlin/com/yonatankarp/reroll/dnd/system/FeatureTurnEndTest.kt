package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a Fighter's turn goes on after its action for a feature it can still use. The fighter stands beside a goblin
// with nowhere to move, so nothing else keeps the turn open.

private val PLAYER = ActorId.PLAYER

private val GOES_ON = emptyList<Occurrence<DndEvent>>()

private val ENDS = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

private fun DndState.afterAction() = running(DndFrame.AfterAction(PLAYER)).events

class FeatureTurnEndTest {
    @Test
    fun `second wind still to use keeps the turn going, even at full health`() {
        // Given
        val skirmish = aSkirmish(aFighter(budget = ACTION_SPENT))
        val expected = GOES_ON

        // When
        val actual = skirmish.afterAction()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with second wind's uses spent the turn ends`() {
        // Given
        val skirmish = aSkirmish(aFighter(budget = ACTION_SPENT, spent = usesSpent("second-wind" to 2)))
        val expected = ENDS

        // When
        val actual = skirmish.afterAction()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `action surge still to use keeps the turn going once the action and bonus action are spent`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_LEVEL_TWO_FIGHTER, budget = ACTION_AND_BONUS_ACTION_SPENT))
        val expected = GOES_ON

        // When
        val actual = skirmish.afterAction()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that surged this turn and spent its action again ends its turn`() {
        // Given
        val surged = aFighter(A_LEVEL_TWO_FIGHTER, budget = ACTION_AND_BONUS_ACTION_SPENT).copy(usedThisTurn = listOf(SURGED))
        val expected = ENDS

        // When
        val actual = aSkirmish(surged).afterAction()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with action surge's use spent the turn ends`() {
        // Given
        val spent = usesSpent("action-surge" to 1)
        val skirmish = aSkirmish(aFighter(A_LEVEL_TWO_FIGHTER, budget = ACTION_AND_BONUS_ACTION_SPENT, spent = spent))
        val expected = ENDS

        // When
        val actual = skirmish.afterAction()

        // Then
        assertEquals(expected, actual)
    }
}
