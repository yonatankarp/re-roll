package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Running from a fight: each foe that has the player in reach spends its Reaction on an Opportunity Attack, in the
// Initiative order, then whether the fight is over is asked, then the escape: the party gets away unless the player is
// down, when its turn simply ends. The fighter on 5,5 and a goblin warrior beside it on 5,4, in a fight the party may
// run from.

private val PLAYER = ActorId.PLAYER

/** What fleeing gives once [foes] are each provoked to slash at the player, provoked [from] its square. */
private fun fleeingPast(foes: List<ActorId>, from: Square? = Square(5, 5)) =
    foes.map { Occurrence.Own(DndEvent.BudgetSpent(it, Actor.Budget.Part.Reaction)) } to
        foes.map { Next.Run(DndFrame.AttackRoll(it, SCIMITAR, PLAYER, opportunity = true, provokedFrom = from)) } +
        Next.Run(DndFrame.CheckCombatEnd) + Next.Run(DndFrame.Escape(PLAYER))

private fun DndState.escaping() = TACTIC_RULES.runFrame(DndFrame.Escape(PLAYER), this, noDice()).let { it.events to it.next }

private fun theFighterBesideAGoblin() =
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4)).thatThePartyMayFlee()

private val GOT_AWAY = listOf(
    Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Flee)),
    Occurrence.Own(DndEvent.CombatEnded),
) to emptyList<Next<DndFrame, DndResume>>()

class FleeTest {
    @Test
    fun `fleeing past a goblin gives it an opportunity attack, then the escape`() {
        // Given
        val expected = fleeingPast(listOf(GOBLIN))

        // When
        val actual = theFighterBesideAGoblin().taking(PLAYER, TurnChoice.Flee(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fleeing past two goblins gives each its attack in the initiative order`() {
        // Given
        val fight = anArena(
            aGoblin(GOBLIN_2) to Square(5, 6), thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4),
        ).thatThePartyMayFlee().onTurn(1)
        val expected = fleeingPast(listOf(GOBLIN_2, GOBLIN))

        // When
        val actual = fight.taking(PLAYER, TurnChoice.Flee(2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fleeing far from every goblin gives no attack`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 15), aGoblin() to Square(5, 4)).thatThePartyMayFlee()
        val expected = fleeingPast(emptyList())

        // When
        val actual = fight.taking(PLAYER, TurnChoice.Flee(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with no square flees past every goblin that has a square`() {
        // Given
        val fight = theFighterBesideAGoblin().withoutSquare(PLAYER)
        val expected = fleeingPast(listOf(GOBLIN), from = null)

        // When
        val actual = fight.taking(PLAYER, TurnChoice.Flee(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no square gives no attack`() {
        // Given
        val fight = theFighterBesideAGoblin().withoutSquare(GOBLIN)
        val expected = fleeingPast(emptyList())

        // When
        val actual = fight.taking(PLAYER, TurnChoice.Flee(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter still up gets away, and the fight ends as fled`() {
        // Given
        val expected = GOT_AWAY

        // When
        val actual = theFighterBesideAGoblin().escaping()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter dropped on the way does not get away, and its turn ends`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), aGoblin() to Square(5, 4)).thatThePartyMayFlee()
        val expected = emptyList<Occurrence<DndEvent>>() to listOf(Next.Run(DndFrame.EndTurn))

        // When
        val actual = fight.escaping()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `getting away ends the fight as fled even where a stand-off would be won`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
            .thatThePartyMayFlee(standOffWins = true)
        val expected = GOT_AWAY

        // When
        val actual = fight.escaping()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `there is nothing to escape once the fight is over`() {
        // Given
        val over = DndState(listOf(thePlayer(SRD_FIGHTER)))
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = over.escaping()

        // Then
        assertEquals(expected, actual)
    }
}
