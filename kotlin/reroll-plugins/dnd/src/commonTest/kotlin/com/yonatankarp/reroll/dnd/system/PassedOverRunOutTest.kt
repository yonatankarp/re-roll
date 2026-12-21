package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What runs out on a turn passed over: an effect held to the end of its bearer's turn, when that turn never came (its
// bearer dead or Stable), ends as the next round's first turn starts, after the turn passes, and not before; a halt
// ends as its own event. The player, then the goblin, then a second goblin, unless a test orders them otherwise.

private val THE_TURN_PASSED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

private val THE_MOCKERY_ENDED: Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.EffectEnded(GOBLIN, mockedBy(ActorId.PLAYER).source, ActorId.PLAYER))

/** The goblin, dead, bearing [effects], between the player and a second goblin, on the second goblin's turn. */
private fun aDeadGoblinBearing(vararg effects: ActiveEffect, calmRounds: Int = 0): DndState = aFight(
    fighter(ActorId.PLAYER), fighter(GOBLIN, Actor.Side.Enemy, hp = 0, effects = effects.toList()), goblin(GOBLIN_2),
    index = 2, calmRounds = calmRounds,
)

/** A goblin's mark on the player until the end of the player's turn in round 1. */
private val SHAKEN = ActiveEffect(
    ActiveEffect.Source.of("test:effect"), GOBLIN, ActiveEffect.What.Changes(Modifier.DisadvantageOnItsNextAttack),
    ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(ActorId.PLAYER, 1, atItsTurnEnd = true),
)

class PassedOverRunOutTest {
    @Test
    fun `a dead goblin's mockery ends as the next round's first turn starts`() {
        // Given
        val fight = aDeadGoblinBearing(mockedBy(ActorId.PLAYER))
        val expected = listOf(THE_TURN_PASSED, THE_MOCKERY_ENDED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin's mockery lasts while the round its turn was passed over goes on`() {
        // Given
        val fight = aDeadGoblinBearing(mockedBy(ActorId.PLAYER)).atTurnOf(ActorId.PLAYER)
        val expected = listOf(THE_TURN_PASSED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin's mockery held to its turn in round 2 lasts as round 2 starts`() {
        // Given
        val fight = aDeadGoblinBearing(mockedBy(ActorId.PLAYER, round = 2))
        val expected = listOf(THE_TURN_PASSED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin's halt ends as its own event as the next round starts`() {
        // Given
        val fight = aDeadGoblinBearing(halted())
        val expected = listOf(THE_TURN_PASSED, THE_HALT_ENDED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin's grovelling, held by nothing but standing, stays as the next round starts`() {
        // Given
        val fight = aDeadGoblinBearing(GROVELLING)
        val expected = listOf(THE_TURN_PASSED)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stable player's mark ends as the next round starts`() {
        // Given
        val stable = fighter(ActorId.PLAYER, hp = 0, successes = 3, effects = listOf(SHAKEN))
        val fight = aFight(goblin(GOBLIN), stable, goblin(GOBLIN_2), index = 2)
        val expected = listOf(THE_TURN_PASSED, Occurrence.Own(DndEvent.EffectEnded(ActorId.PLAYER, SHAKEN.source, GOBLIN)))

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a round that begins a stand-off ends the fight, the mockery left to the fight's end`() {
        // Given
        val fight = aDeadGoblinBearing(mockedBy(ActorId.PLAYER), calmRounds = 9)
        val won = Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Victory))
        val expected = listOf(THE_TURN_PASSED, won, Occurrence.Own(DndEvent.CombatEnded))

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }
}
