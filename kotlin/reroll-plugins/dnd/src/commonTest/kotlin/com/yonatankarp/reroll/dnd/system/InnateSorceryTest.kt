package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Innate Sorcery offered and taken: with the Bonus Action and a use of its two left, it spends both and leaves its two
// changes on the sorcerer for a minute of the fight, ten rounds. The sorcerer 20 feet from a goblin, in the third round.

private val PLAYER = ActorId.PLAYER

private val BOTH_USES_SPENT = Actor.Spent(mapOf(Actor.Resource.of("innate-sorcery") to 2))

class InnateSorceryTest {
    @Test
    fun `a fresh sorcerer may unleash innate sorcery`() {
        // Given
        val expected = true

        // When
        val actual = INNATE_SORCERY_OPTION in aGoblinOffFromTheSorcerer().offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer with both uses spent may not unleash it`() {
        // Given
        val expected = false

        // When
        val actual = INNATE_SORCERY_OPTION in aGoblinOffFromTheSorcerer(aSorcerer(spent = BOTH_USES_SPENT)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer with its bonus action spent may not unleash it`() {
        // Given
        val expected = false

        // When
        val actual = INNATE_SORCERY_OPTION in aGoblinOffFromTheSorcerer(aSorcerer(budget = BONUS_ACTION_SPENT)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `unleashing spends the bonus action and a use and changes the sorcerer for ten rounds`() {
        // Given
        val paid = listOf(
            DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction),
            DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("innate-sorcery"), 1),
        )
        val expected = (paid + unleashed(13).map { DndEvent.EffectAdded(PLAYER, it) }).map { Occurrence.Own(it) }

        // When
        val actual = aGoblinOffFromTheSorcerer().inRound(3).running(DndFrame.TakeAction(PLAYER, UNLEASHING)).events

        // Then
        assertEquals(expected, actual)
    }
}
