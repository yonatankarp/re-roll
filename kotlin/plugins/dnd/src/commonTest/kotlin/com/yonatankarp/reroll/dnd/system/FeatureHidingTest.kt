package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.thiefPregen
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.STEADY_AIM
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Using a feature gives a hidden creature away, once what it costs is paid and before it does anything: Second Wind,
// Action Surge and Steady Aim alike. The hider on 5,5 and a goblin on 5,1.

private val PLAYER = ActorId.PLAYER

private val FOUND_OUT = Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:hide"), null))

private fun eventsOf(user: Actor, use: DndFrame.TakeAction, vararg faces: Int) =
    ARENA_RULES.runFrame(use, anArena(user to Square(5, 5), aGoblin() to Square(5, 1)), ScriptedDice(faces.toList())).events

class FeatureHidingTest {
    @Test
    fun `a hidden fighter's second wind gives it away after the use is spent`() {
        // Given
        val fighter = thePlayer(SRD_FIGHTER, effects = hiding(PLAYER), hp = 3)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("second-wind"), 1)),
            FOUND_OUT,
            Occurrence.Own(DndEvent.Healed(PLAYER, 6)),
        )

        // When
        val actual = eventsOf(fighter, USING_SECOND_WIND, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden fighter's action surge gives it away before the action comes back`() {
        // Given
        val fighter = thePlayer(SRD_FIGHTER, effects = hiding(PLAYER))
            .copy(build = A_LEVEL_TWO_FIGHTER, budget = Actor.Budget(action = false, bonusAction = true, reaction = true))
        val expected = listOf(
            Occurrence.Own(DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("action-surge"), 1)),
            FOUND_OUT,
            Occurrence.Own(DndEvent.ActionRegained(PLAYER)),
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, SURGED)),
        )

        // When
        val actual = eventsOf(fighter, USING_ACTION_SURGE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden rogue taking steady aim gives itself away before it aims`() {
        // Given
        val rogue = thePlayer(SRD_ROGUE, effects = hiding(PLAYER)).copy(build = thiefPregen().built())
        val aim = DndFrame.TakeAction(PLAYER, TurnChoice.UseFeature(PLAYER, STEADY_AIM.id, 0, "Steady Aim"))
        val expected = listOf(Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)), FOUND_OUT)

        // When: what comes first, before its two effects
        val actual = eventsOf(rogue, aim).take(2)

        // Then
        assertEquals(expected, actual)
    }
}
