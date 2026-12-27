package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What runs out as the turn passes is logged right after it, bearer by bearer: each effect once on each who bears it,
// then what lasts until the end of a turn now begun; a turn passed over's run-outs come after; a stand-off logs none.

private val PLAYER = ActorId.PLAYER
private val THE_TURN_PASSED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)
private val THE_GOBLINS_DODGE = tookThe(Tactic.Dodge, by = GOBLIN)

private fun ranOut(actor: ActorId, effect: ActiveEffect): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.EffectRanOut(actor, effect))

class TurnPassingTest {
    @Test
    fun `as the goblin's turn comes its dodge runs out, logged after the turn passes`() {
        // Given
        val fight = aFight(fighter(PLAYER), fighter(GOBLIN, Actor.Side.Enemy, effects = listOf(THE_GOBLINS_DODGE)))
        val expected = listOf(THE_TURN_PASSED, ranOut(GOBLIN, THE_GOBLINS_DODGE))

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge running out ends once on each who bears it, however many times, bearer by bearer`() {
        // Given
        val fight = aFight(
            fighter(PLAYER, effects = listOf(THE_GOBLINS_DODGE, THE_GOBLINS_DODGE)),
            fighter(GOBLIN, Actor.Side.Enemy, effects = listOf(THE_GOBLINS_DODGE)),
        )
        val expected = listOf(THE_TURN_PASSED, ranOut(PLAYER, THE_GOBLINS_DODGE), ranOut(GOBLIN, THE_GOBLINS_DODGE))

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the fighter's turn comes its shield runs out before its acid narrows to this turn`() {
        // Given
        val acid = acidFrom(PLAYER)
        val fight = aFight(
            goblin(GOBLIN_2),
            fighter(PLAYER, effects = listOf(acid, shieldFrom(PLAYER))),
        )
        val expected = listOf(THE_TURN_PASSED, ranOut(PLAYER, shieldFrom(PLAYER)), Occurrence.Own(DndEvent.EffectNarrowed(PLAYER, acid)))

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin's dodge runs out as its turn is passed over, before its mockery ends as the round starts`() {
        // Given
        val dead = fighter(GOBLIN, Actor.Side.Enemy, hp = 0, effects = listOf(mockedBy(PLAYER), THE_GOBLINS_DODGE))
        val fight = aFight(fighter(PLAYER), goblin(GOBLIN_2), dead, index = 1)
        val mockeryEnded = Occurrence.Own(DndEvent.EffectEnded(GOBLIN, mockedBy(PLAYER).source, PLAYER))
        val expected = listOf(THE_TURN_PASSED, ranOut(GOBLIN, THE_GOBLINS_DODGE), mockeryEnded)

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a round that begins a stand-off ends the fight with the fighter's shield not logged as running out`() {
        // Given
        val fight = aFight(fighter(PLAYER, effects = listOf(shieldFrom(PLAYER))), goblin(GOBLIN), index = 1, calmRounds = 9)
        val won = Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Victory))
        val expected = listOf(THE_TURN_PASSED, won, Occurrence.Own(DndEvent.CombatEnded))

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vex whose time is up as the fighter's turn comes runs out and is not narrowed`() {
        // Given
        val vex = vexing(PLAYER).copy(runsOut = ActiveEffect.RunsOut(PLAYER, 1))
        val fight = aFight(goblin(GOBLIN), fighter(PLAYER, effects = listOf(vex)))
        val expected = listOf(THE_TURN_PASSED, ranOut(PLAYER, vex))

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin's dodge held to its turn's end runs out once as its place is passed over`() {
        // Given
        val dodge = THE_GOBLINS_DODGE.copy(runsOut = ActiveEffect.RunsOut(GOBLIN, 1, atItsTurnEnd = true))
        val dead = fighter(GOBLIN, Actor.Side.Enemy, hp = 0, effects = listOf(dodge))
        val fight = aFight(fighter(PLAYER), goblin(GOBLIN_2), dead, index = 1)
        val expected = listOf(THE_TURN_PASSED, ranOut(GOBLIN, dodge))

        // When
        val actual = fight.played(DndFrame.FinishTurn).events

        // Then
        assertEquals(expected, actual)
    }
}
