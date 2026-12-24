package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals

// An Opportunity Attack costs its attacker's Reaction as it is first rolled, and its reroll costs none, since the first
// roll spent it. One a damaged save holds, fresh and with no Reaction left, is let pass. The goblin's turn: it sets out
// from 5,4 beside the fighter (longsword +5) on 5,5, who strikes at it.

private val PLAYER = ActorId.PLAYER

private val NO_REACTION = Actor.Budget(action = true, bonusAction = true, reaction = false)

private val THE_FIGHTERS_ATTACK = DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN, opportunity = true, provokedFrom = Square(5, 4))

private val ITS_REROLL = DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, opportunity = true, provokedFrom = Square(5, 4))

private val ITS_REACTION = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Reaction))

/** The goblin setting out past the fighter, inspired, with its Reaction whole unless [budget] says otherwise. */
private fun theGoblinSettingOut(budget: Actor.Budget = Actor.Budget.Whole): DndState =
    anArena(thePlayer(SRD_FIGHTER).copy(heroicInspiration = true, budget = budget) to Square(5, 5), aGoblin() to Square(5, 4))
        .onTurnOf(GOBLIN)

private fun DndState.ran(frame: DndFrame, vararg faces: Int): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(frame, this, ScriptedDice(faces.toList()))

/** What a frame gave, as a test compares it: its events and what comes next. */
private fun SystemResult<DndEvent, DndFrame, DndResume>.shown() = events to next

class OpportunityAttackReactionTest {
    @Test
    fun `a fresh opportunity attack whose attacker has no reaction left is let pass, nothing rolled, spent or thrown`() {
        // Given
        val fight = theGoblinSettingOut(budget = NO_REACTION)
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = fight.ran(THE_FIGHTERS_ATTACK, 15).shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the reroll of an opportunity attack is rolled though the first roll spent the reaction, spending none again`() {
        // Given: the first roll missed on a 2 and spent the fighter's Reaction
        val fight = theGoblinSettingOut()
        val missed = fight.after(fight.ran(THE_FIGHTERS_ATTACK, 2).events)
        val expected = listOf(Occurrence.Own(DndEvent.InspirationSpent(PLAYER)), reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT)) to
            listOf(Next.Run(DndFrame.ApplyHit(PLAYER, LONGSWORD, GOBLIN, critical = false, edge = Edge.None)))

        // When
        val actual = missed.ran(ITS_REROLL, 12).shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack saved as a reroll while its attacker still has its reaction spends it`() {
        // Given: a damaged save marks the fresh attack a reroll
        val fight = theGoblinSettingOut()
        val expected = listOf(ITS_REACTION, reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT))

        // When
        val actual = fight.ran(THE_FIGHTERS_ATTACK.copy(again = true), 12).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack saved as a reroll whose attacker has no reaction left is rolled`() {
        // Given
        val fight = theGoblinSettingOut(budget = NO_REACTION)
        val expected = listOf(reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT))

        // When
        val actual = fight.ran(THE_FIGHTERS_ATTACK.copy(again = true), 12).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on the attacker's own turn with no reaction left is rolled, being no opportunity attack`() {
        // Given
        val fight = theGoblinSettingOut(budget = NO_REACTION).onTurnOf(PLAYER)
        val expected = listOf(reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT))

        // When
        val actual = fight.ran(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), 12).events

        // Then
        assertEquals(expected, actual)
    }
}
