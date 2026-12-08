package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Raging: the Bonus Action and a rage spent, then Rage's changes on the barbarian for ten minutes of the fight, a hundred
// rounds, and the end of its Concentration if it holds one. The barbarian beside a goblin, in the third round.

private val PLAYER = ActorId.PLAYER

private val PAID = listOf(
    DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction),
    DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("rage"), 1),
)

private fun DndState.raged() = running(DndFrame.TakeAction(PLAYER, RAGING)).events

private fun raging(barbarian: Actor = aBarbarian()) = aGoblinBesideTheBarbarian(barbarian).inRound(3)

class RageTakenTest {
    @Test
    fun `raging spends the bonus action and a rage and changes the barbarian for a hundred rounds`() {
        // Given
        val expected = (PAID + raged(103).map { DndEvent.EffectAdded(PLAYER, it) }).map { Occurrence.Own(it) }

        // When
        val actual = raging().raged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `raging ends the barbarian's concentration after its changes`() {
        // Given
        val concentrating = aBarbarian().copy(concentratingOn = BLESSING)
        val expected = (PAID + raged(103).map { DndEvent.EffectAdded(PLAYER, it) } + DndEvent.ConcentrationEnded(PLAYER))
            .map { Occurrence.Own(it) }

        // When
        val actual = raging(concentrating).raged()

        // Then
        assertEquals(expected, actual)
    }
}
