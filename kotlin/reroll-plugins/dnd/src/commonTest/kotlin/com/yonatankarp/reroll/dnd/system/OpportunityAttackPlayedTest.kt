package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Opportunity Attacks and running away played out frame by frame on scripted dice, as the engine runs them: the
// attack, the hit it may deal, and then the walk finishing or the escape. A goblin warrior on 5,4 beside the player on
// 5,5 (the fighter, Armor Class 19 and 12 Hit Points, or the cleric), the first creature's turn.

private val PLAYER = ActorId.PLAYER
private val NOTHING = emptyList<Occurrence<DndEvent>>()

private fun ran(frame: DndFrame, vararg events: DndEvent) = FrameRun(frame, events.map { Occurrence.Own(it) })

private fun reaction(of: ActorId) = DndEvent.BudgetSpent(of, Actor.Budget.Part.Reaction)

private fun slashed(roll: Int, total: Int, hit: Boolean) =
    reported(GOBLIN, SCIMITAR, roll, total, PLAYER, 19, if (hit) A_HIT else A_MISS)

private val THE_GOBLINS_ATTACK = DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER, opportunity = true, provokedFrom = Square(5, 5))
private val ITS_HIT = DndFrame.ApplyHit(GOBLIN, SCIMITAR, PLAYER, critical = false, edge = Edge.None)
private val FLED = DndFrame.TakeAction(PLAYER, TurnChoice.Flee(1))

class OpportunityAttackPlayedTest {
    @Test
    fun `the goblin misses the fleeing fighter and the party gets away`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4)).thatThePartyMayFlee()
        val expected = listOf(
            ran(FLED),
            FrameRun(THE_GOBLINS_ATTACK, listOf(Occurrence.Own(reaction(GOBLIN)), slashed(2, 6, hit = false))),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
            FrameRun(
                DndFrame.Escape(PLAYER),
                listOf(
                    Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Flee)),
                    Occurrence.Own(DndEvent.CombatEnded),
                    leavingUntouched(GOBLIN),
                ),
            ),
        ) to null

        // When
        val actual = fight.playedOut(FLED, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin hits the fleeing fighter, which still gets away`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4)).thatThePartyMayFlee()
        val expected = listOf(
            ran(FLED),
            FrameRun(THE_GOBLINS_ATTACK, listOf(Occurrence.Own(reaction(GOBLIN)), slashed(15, 19, hit = true))),
            ran(ITS_HIT, DndEvent.Damaged(PLAYER, 5, critical = false, massive = false, type = DamageType.Slashing)),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
            FrameRun(
                DndFrame.Escape(PLAYER),
                listOf(
                    Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Flee)),
                    Occurrence.Own(DndEvent.CombatEnded),
                    leavingUntouched(GOBLIN),
                ),
            ),
        ) to null

        // When
        val actual = fight.playedOut(FLED, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin drops the fleeing fighter alone, the party is defeated and its turn ends`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 1) to Square(5, 5), aGoblin() to Square(5, 4))
            .thatThePartyMayFlee()
        val expected = listOf(
            ran(FLED),
            FrameRun(THE_GOBLINS_ATTACK, listOf(Occurrence.Own(reaction(GOBLIN)), slashed(15, 19, hit = true))),
            FrameRun(
                ITS_HIT,
                listOf(
                    Occurrence.Own(DndEvent.Damaged(PLAYER, 5, critical = false, massive = false, type = DamageType.Slashing)),
                    Occurrence.Told(NarrativeEvent.ActorDowned(PLAYER)),
                ),
            ),
            FrameRun(DndFrame.CheckCombatEnd, listOf(Occurrence.Told(NarrativeEvent.PartyDefeated))),
            FrameRun(DndFrame.CheckCombatEnd, listOf(Occurrence.Told(NarrativeEvent.PartyDefeated))),
            FrameRun(DndFrame.Escape(PLAYER), NOTHING),
            ran(DndFrame.EndTurn, DndEvent.TurnAdvanced),
        ) to null

        // When
        val actual = fight.playedOut(FLED, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin drops the fighter walking away, which falls where it stood and its turn ends`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, hp = 1) to Square(5, 5), anAlly() to Square(20, 20), aGoblin() to Square(5, 4),
        )
        val walk = DndFrame.Move(PLAYER, Square(5, 7))
        val expected = listOf(
            ran(walk),
            FrameRun(THE_GOBLINS_ATTACK, listOf(Occurrence.Own(reaction(GOBLIN)), slashed(15, 19, hit = true))),
            FrameRun(
                ITS_HIT,
                listOf(
                    Occurrence.Own(DndEvent.Damaged(PLAYER, 5, critical = false, massive = false, type = DamageType.Slashing)),
                    Occurrence.Told(NarrativeEvent.ActorDowned(PLAYER)),
                ),
            ),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
            FrameRun(DndFrame.FinishMove(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7")), NOTHING),
            ran(DndFrame.EndTurn, DndEvent.TurnAdvanced),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
        ) to null

        // When
        val actual = fight.playedOut(walk, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin hits the fighter walking away, which gets there all the same`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val walk = DndFrame.Move(PLAYER, Square(5, 7))
        val expected = listOf(
            ran(walk),
            FrameRun(THE_GOBLINS_ATTACK, listOf(Occurrence.Own(reaction(GOBLIN)), slashed(15, 19, hit = true))),
            ran(ITS_HIT, DndEvent.Damaged(PLAYER, 5, critical = false, massive = false, type = DamageType.Slashing)),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
            ran(DndFrame.FinishMove(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7")), DndEvent.Moved(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
        ) to null

        // When
        val actual = fight.playedOut(walk, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric hits a goblin walking away, which gets there all the same`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_CLERIC) to Square(5, 5))
        val walk = DndFrame.Move(GOBLIN, Square(5, 2))
        val expected = listOf(
            ran(walk),
            FrameRun(DndFrame.AttackRoll(PLAYER, MACE, GOBLIN, opportunity = true, provokedFrom = Square(5, 4)), listOf(Occurrence.Own(reaction(PLAYER)), reported(PLAYER, MACE, 15, 18, GOBLIN, 15, A_HIT))),
            ran(
                DndFrame.ApplyHit(PLAYER, MACE, GOBLIN, critical = false, edge = Edge.None),
                DndEvent.Damaged(GOBLIN, 4, critical = false, massive = false, type = DamageType.Bludgeoning),
            ),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
            ran(DndFrame.FinishMove(GOBLIN, Square(5, 2), 10, path = through("5,4 4,3 5,2")), DndEvent.Moved(GOBLIN, Square(5, 2), 10, path = through("5,4 4,3 5,2"))),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
        ) to null

        // When
        val actual = fight.playedOut(walk, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric drops the last goblin walking away, which ends the fight before the walk finishes`() {
        // Given
        val fight = anArena(aGoblin(hp = 1) to Square(5, 4), thePlayer(SRD_CLERIC) to Square(5, 5))
        val walk = DndFrame.Move(GOBLIN, Square(5, 2))
        val expected = listOf(
            ran(walk),
            FrameRun(DndFrame.AttackRoll(PLAYER, MACE, GOBLIN, opportunity = true, provokedFrom = Square(5, 4)), listOf(Occurrence.Own(reaction(PLAYER)), reported(PLAYER, MACE, 15, 18, GOBLIN, 15, A_HIT))),
            FrameRun(
                DndFrame.ApplyHit(PLAYER, MACE, GOBLIN, critical = false, edge = Edge.None),
                listOf(
                    Occurrence.Own(DndEvent.Damaged(GOBLIN, 4, critical = false, massive = false, type = DamageType.Bludgeoning)),
                    Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN)),
                ),
            ),
            FrameRun(
                DndFrame.CheckCombatEnd,
                listOf(
                    Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Victory)),
                    Occurrence.Own(DndEvent.CombatEnded),
                ),
            ),
            FrameRun(DndFrame.FinishMove(GOBLIN, Square(5, 2), 10, path = through("5,4 4,3 5,2")), NOTHING),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
        ) to null

        // When
        val actual = fight.playedOut(walk, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric drops a goblin walking away while another fights on, which ends the fallen goblins turn`() {
        // Given
        val fight = anArena(
            aGoblin(hp = 1) to Square(5, 4), thePlayer(SRD_CLERIC) to Square(5, 5), aGoblin(GOBLIN_2) to Square(20, 20),
        )
        val walk = DndFrame.Move(GOBLIN, Square(5, 2))
        val expected = listOf(
            ran(walk),
            FrameRun(DndFrame.AttackRoll(PLAYER, MACE, GOBLIN, opportunity = true, provokedFrom = Square(5, 4)), listOf(Occurrence.Own(reaction(PLAYER)), reported(PLAYER, MACE, 15, 18, GOBLIN, 15, A_HIT))),
            FrameRun(
                DndFrame.ApplyHit(PLAYER, MACE, GOBLIN, critical = false, edge = Edge.None),
                listOf(
                    Occurrence.Own(DndEvent.Damaged(GOBLIN, 4, critical = false, massive = false, type = DamageType.Bludgeoning)),
                    Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN)),
                ),
            ),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
            FrameRun(DndFrame.FinishMove(GOBLIN, Square(5, 2), 10, path = through("5,4 4,3 5,2")), NOTHING),
            ran(DndFrame.EndTurn, DndEvent.TurnAdvanced),
            FrameRun(DndFrame.CheckCombatEnd, NOTHING),
        ) to null

        // When
        val actual = fight.playedOut(walk, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter with heroic inspiration missing a goblin walking away is asked whether to reroll`() {
        // Given
        val inspired = thePlayer(SRD_FIGHTER).copy(heroicInspiration = true)
        val fight = anArena(aGoblin() to Square(5, 4), inspired to Square(5, 5))
        val walk = DndFrame.Move(GOBLIN, Square(5, 2))
        val expected = listOf(
            ran(walk),
            FrameRun(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN, opportunity = true, provokedFrom = Square(5, 4)), listOf(Occurrence.Own(reaction(PLAYER)), reported(PLAYER, LONGSWORD, 2, 7, GOBLIN, 15, A_MISS))),
        ) to "dnd5.5e:inspiration:player"

        // When
        val actual = fight.playedOut(walk, 2)

        // Then
        assertEquals(expected, actual)
    }
}
