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

// A fight its encounter says is won once so many of a line fall is won then, foes still standing or not: each of the
// line down counts, and so does one gone from the fight, but not one still to arrive.

private val PLAYER = ActorId.PLAYER
private val THE_BOSS = ActorId("boss")
private val FIRST_GOBLIN = ActorId("goblin-1")
private val SECOND_GOBLIN = ActorId("goblin-2")

private val WON = listOf(
    Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Victory)),
    Occurrence.Own(DndEvent.CombatEnded),
)

private val NOT_OVER = emptyList<Occurrence<DndEvent>>()

/** A plan with the [endings] its encounter set out, and the monsters still to [arrive]. */
private fun endingWhen(vararg endings: FightPlan.Ending, arrive: List<FightPlan.Arrival> = emptyList()) =
    FightPlan(arrive, emptyMap(), endings.toList())

private fun checked(fight: DndState) = THE_RULES.runFrame(DndFrame.CheckCombatEnd, fight, noDice()).events

class FightWonEarlyTest {
    @Test
    fun `the boss falling wins the fight with goblins still standing`() {
        // Given
        val fight = aFight(
            fighter(PLAYER), goblin(THE_BOSS, hp = 0), goblin(FIRST_GOBLIN),
            plan = endingWhen(FightPlan.Ending(listOf(THE_BOSS), 1)),
        )
        val expected = WON

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one of two goblins falling does not win a fight both must fall in`() {
        // Given
        val fight = aFight(
            fighter(PLAYER), goblin(FIRST_GOBLIN, hp = 0), goblin(SECOND_GOBLIN), goblin(THE_BOSS),
            plan = endingWhen(FightPlan.Ending(listOf(FIRST_GOBLIN, SECOND_GOBLIN), 2)),
        )
        val expected = NOT_OVER

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin gone from the fight counts as fallen beside one down`() {
        // Given
        val fight = aFight(
            fighter(PLAYER), goblin(FIRST_GOBLIN, hp = 0), goblin(THE_BOSS),
            plan = endingWhen(FightPlan.Ending(listOf(FIRST_GOBLIN, SECOND_GOBLIN), 2)),
        )
        val expected = WON

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin still to arrive has not fallen`() {
        // Given
        val fight = aFight(
            fighter(PLAYER), goblin(FIRST_GOBLIN, hp = 0), goblin(THE_BOSS),
            plan = endingWhen(
                FightPlan.Ending(listOf(FIRST_GOBLIN, SECOND_GOBLIN), 2),
                arrive = listOf(FightPlan.Arrival(Arrives.Round(3), SECOND_GOBLIN, Monster.Id(GOBLIN_WARRIOR), null)),
            ),
        )
        val expected = NOT_OVER

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party all down loses though the boss fell too`() {
        // Given
        val fight = aFight(
            fighter(PLAYER, hp = 0), goblin(THE_BOSS, hp = 0), goblin(FIRST_GOBLIN),
            plan = endingWhen(FightPlan.Ending(listOf(THE_BOSS), 1)),
        )
        val expected = listOf(Occurrence.Told(NarrativeEvent.PartyDefeated))

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the boss falling finds the fight's loot with goblins still standing`() {
        // Given
        val fight = aFight(
            fighter(PLAYER), goblin(THE_BOSS, hp = 0), goblin(FIRST_GOBLIN),
            loot = REARGUARD_LOOT, plan = endingWhen(FightPlan.Ending(listOf(THE_BOSS), 1)),
        )
        val expected = listOf(REARGUARD_LOOT.gold to REARGUARD_LOOT.items)

        // When
        val actual = checked(fight).mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.TreasureFound }
            .map { it.gold to it.items }

        // Then
        assertEquals(expected, actual)
    }
}
