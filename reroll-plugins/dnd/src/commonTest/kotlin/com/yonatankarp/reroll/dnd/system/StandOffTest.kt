package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stand-off: the player and a goblin (a dead one beside it) only end their turns. When the turn passes into round
// 11, the tenth round in a row with no one hurt has begun, and the fight ends.

private val PLAYER = ActorId.PLAYER
private val PASSED = Occurrence.Own(DndEvent.TurnAdvanced)
private val ENDED = Occurrence.Own(DndEvent.CombatEnded)

private fun aStandOff(canFlee: Boolean, standOffWins: Boolean): DndState = aFight(
    fighter(PLAYER), goblin(ActorId("goblin-1")), goblin(ActorId("goblin-2"), hp = 0),
    options = Encounter.Options(canFlee, standOffWins, defeatContinues = false),
    loot = REARGUARD_LOOT,
)

private fun wonEnding() = Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Victory))

/** Every turn's events as the stand-off is played out, and the run after it. */
private fun playedOut(fight: DndState) = played(fight, turns = 30, noDice()).let { (taken, after) ->
    taken.map { it.events } to after
}

class StandOffTest {
    @Test
    fun `with no way out a stand-off is won, without the loot, as round 11 begins`() {
        // Given
        val ending = listOf(PASSED, wonEnding(), ENDED)
        val expected = List(19) { listOf(PASSED) } + listOf(ending) to DndState(listOf(fighter(PLAYER)), foughtSinceSceneStep = true)

        // When
        val actual = playedOut(aStandOff(canFlee = false, standOffWins = false))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where the story lets the party go, a stand-off ends with it withdrawing`() {
        // Given
        val withdrawn = Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Flee))
        // The goblin still standing is kept as the party left it, the slain one is not.
        val expected = listOf(PASSED, withdrawn, ENDED, leavingUntouched(ActorId("goblin-1")))

        // When
        val actual = playedOut(aStandOff(canFlee = true, standOffWins = false)).first.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where the way out is only the story's retreat, a stand-off is still won`() {
        // Given
        val ending = listOf(PASSED, wonEnding(), ENDED)
        val expected = ending

        // When
        val actual = playedOut(aStandOff(canFlee = true, standOffWins = true)).first.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nine calm rounds begun are not yet a stand-off`() {
        // Given: the goblin's turn ends round 9
        val fight = aFight(fighter(PLAYER), goblin(ActorId("goblin-1")), index = 1, round = 9, calmRounds = 8)
        val expected = listOf(PASSED)

        // When
        val actual = THE_RULES.runFrame(DndFrame.EndTurn, fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster kept until a goblin is bloodied does not hold off a stand-off while the goblin stays above half`() {
        // Given: the goblin's turn ends round 10, the goblin one Hit Point above half, the chief still kept
        val kept = FightPlan(
            listOf(FightPlan.Arrival(Arrives.Bloodied(GOBLIN_WARRIOR), ActorId("chief-1"), Monster.Id(GOBLIN_CHIEF), null)),
            emptyMap(), emptyList(),
        )
        val fight = aFight(fighter(PLAYER), goblin(ActorId("goblin-1"), hp = 6), index = 1, round = 10, calmRounds = 9, plan = kept)
        val expected = listOf(PASSED, wonEnding(), ENDED)

        // When
        val actual = THE_RULES.runFrame(DndFrame.EndTurn, fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }
}
