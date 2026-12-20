package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What runs out as a turn ends: an effect held to the end of its bearer's turn in a round ends with that turn alone,
// not with another's, not a round early, and later when that turn was passed over; one that runs out as a turn starts
// is left to it; a halt ends as its own event only, before the others. The cleric on 5,5, the goblin on 5,1,
// another on 9,1.

private val THE_TURN_PASSED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

private val THE_MOCKERY_ENDED: Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.EffectEnded(GOBLIN, mockedBy(ActorId.PLAYER).source, ActorId.PLAYER))

private fun theGoblinBearing(vararg effects: ActiveEffect): DndState =
    anArena(aMockingCleric() to Square(5, 5), aGoblin(effects = effects.toList()) to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1))

class TurnEndRunOutTest {
    @Test
    fun `the cleric's own turn ending leaves the goblin mocked`() {
        // Given
        val fight = theGoblinBearing(mockedBy(ActorId.PLAYER))
        val expected = listOf(THE_TURN_PASSED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's turn ending a round before its mockery runs out leaves it mocked`() {
        // Given
        val fight = theGoblinBearing(mockedBy(ActorId.PLAYER, round = 2)).atTurnOf(GOBLIN)
        val expected = listOf(THE_TURN_PASSED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a halt ending with the goblin's turn is told as the halt's end alone`() {
        // Given
        val fight = theGoblinBearing(halted()).atTurnOf(GOBLIN)
        val expected = listOf(THE_HALT_ENDED, THE_TURN_PASSED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect that runs out as the goblin's turn starts is left to the turn's start`() {
        // Given
        val barred = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.NoOpportunityAttacks),
            ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(GOBLIN, 1),
        )
        val fight = theGoblinBearing(barred).atTurnOf(GOBLIN)
        val expected = listOf(THE_TURN_PASSED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mockery whose turn was passed over ends as the goblin's next turn ends`() {
        // Given
        val fight = theGoblinBearing(mockedBy(ActorId.PLAYER, round = 1)).atTurnOf(GOBLIN, round = 2)
        val expected = listOf(THE_MOCKERY_ENDED, THE_TURN_PASSED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a halted and mocked goblin's turn ends the halt, then the mockery, then passes`() {
        // Given
        val fight = theGoblinBearing(halted(), mockedBy(ActorId.PLAYER)).atTurnOf(GOBLIN)
        val expected = listOf(THE_HALT_ENDED, THE_MOCKERY_ENDED, THE_TURN_PASSED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }
}
