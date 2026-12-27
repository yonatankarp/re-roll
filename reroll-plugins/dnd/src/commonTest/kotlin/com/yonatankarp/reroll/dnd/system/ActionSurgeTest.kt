package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.ACTION_SURGE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A level two Fighter using Action Surge once its action is spent: a use spent, the action back, and the surge marked
// for the turn. The fighter stands beside a goblin with nowhere to move. As a companion, what the party's judge weighs the
// surge worth: a round of what the fighter deals, at what a point of damage on an average foe is worth, less the use.

private val PLAYER = ActorId.PLAYER

class ActionSurgeTest {
    @Test
    fun `action surge spends its use, gives the action back and marks the turn`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_LEVEL_TWO_FIGHTER, hp = 3, budget = ACTION_SPENT))
        val expected = listOf(
            DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("action-surge"), 1),
            DndEvent.ActionRegained(PLAYER),
            DndEvent.OncePerTurnUsed(PLAYER, SURGED),
        ).map { Occurrence.Own(it) }

        // When
        val actual = skirmish.running(USING_ACTION_SURGE).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after action surge, whether the fight is over is checked, then whether the turn goes on`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_LEVEL_TWO_FIGHTER, hp = 3, budget = ACTION_SPENT))
        val expected = listOf(DndFrame.CheckCombatEnd, DndFrame.AfterAction(PLAYER))

        // When
        val actual = skirmish.running(USING_ACTION_SURGE).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `surged with its bonus action left the fighter is asked its whole turn again, second wind and all`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_LEVEL_TWO_FIGHTER, hp = 3, budget = ACTION_SPENT))
        val surged = skirmish.after(skirmish.running(USING_ACTION_SURGE).events)
        val expected = "dnd5.5e:turn:player:1:ab0" to listOf(
            "weapon:${SrdItems.longsword}|goblin", "weapon:${SrdItems.shortbow}|goblin", SECOND_WIND_OPTION.id.value,
            "unarmed-strike|goblin",
        )

        // When
        val actual = checkNotNull(THE_RULES.nextDecision(surged)).let { decision ->
            decision.id to decision.options.map { it.id.value }.filterNot { it.startsWith("tactic:") || it == "pass" }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `surged with its bonus action spent the fighter is asked for its action alone`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_LEVEL_TWO_FIGHTER, hp = 3, budget = ACTION_AND_BONUS_ACTION_SPENT))
        val surged = skirmish.after(skirmish.running(USING_ACTION_SURGE).events)
        val expected = "dnd5.5e:turn:player:1:a0" to listOf(
            "weapon:${SrdItems.longsword}|goblin", "weapon:${SrdItems.shortbow}|goblin", "unarmed-strike|goblin",
        )

        // When
        val actual = checkNotNull(THE_RULES.nextDecision(surged)).let { decision ->
            decision.id to decision.options.map { it.id.value }.filterNot { it.startsWith("tactic:") || it == "pass" }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `to a companion whose action is spent the surge is worth a round of what it deals at an average foe's rate`() {
        // Given
        val fight = theCompanionAmong(aCompanion(build = A_LEVEL_TWO_FIGHTER, budget = ACTION_SPENT), aGoblin() to Square(5, 4))
        val expected = 0.7494510761718751

        // When
        val actual = fight.worthOfTheTurns(TurnChoice.UseFeature(ALLY, ACTION_SURGE.id, 0, "Action Surge"))

        // Then
        assertEquals(expected, checkNotNull(actual), 1e-12)
    }
}
