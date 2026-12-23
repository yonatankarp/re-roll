package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight wholly underwater: a save keeps that it is, in the fight going on and in the event that began it, and the
// breath a creature holds and the levels it gained suffocating; a fight out of the water is written as it always was,
// with no word of water.

private val HOLDING_ITS_BREATH = ActiveEffect(
    ActiveEffect.Source.of("breath"), THE_GOBLIN, ActiveEffect.What.HoldingBreath, ActiveEffect.Lasts.UntilEnded,
    runsOut = ActiveEffect.RunsOut(THE_GOBLIN, 11),
)

private val SUFFOCATED = ActiveEffect(ActiveEffect.Source.of("suffocation"), THE_GOBLIN, ActiveEffect.What.Suffocated, ActiveEffect.Lasts.UntilEnded)

private val A_GOBLIN_UNDERWATER = Actor(
    THE_GOBLIN, Actor.Side.Enemy, 7, 0, Actor.DeathSaves.None, listOf(HOLDING_ITS_BREATH, SUFFOCATED), Actor.Exhaustion.of(1),
    Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null, false,
    Monster.Id(GOBLIN_WARRIOR),
)

private fun aFight(underwater: Boolean) = Combat(
    THE_REARGUARD, listOf(ActorId.PLAYER, THE_GOBLIN, THE_ROGUE), 0, 1, THE_PLACEMENT, THE_GROUND.underwater(), SOMEWHERE_TO_FLEE,
    null, 0, emptyMap(), null, emptyList(), null, FightPlan.NONE, underwater = underwater,
)

class UnderwaterSavedTest {
    @Test
    fun `a fight underwater reads back underwater with the breath held and the suffocation`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF, A_GOBLIN_UNDERWATER), combat = aFight(true)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the start of a fight underwater reads back underwater`() {
        // Given
        val started = DndEvent.CombatStarted(
            THE_REARGUARD, listOf(A_GOBLIN_UNDERWATER), listOf(THE_GOBLIN), THE_PLACEMENT, THE_GROUND.underwater(),
            SOMEWHERE_TO_FLEE, null, PartyShare.of(1.0), null, FightPlan.NONE, underwater = true,
        )
        val save = aSaveHolding(events = listOf(started))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight out of the water reads back out of it`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR), combat = aFight(false)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }
}
