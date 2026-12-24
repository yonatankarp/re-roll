package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A strike back is cast only by the creature that took the damage, and only for damage taken. A save is read before
// its state is known, so a damaged one can hold a strike back no creature could take: that plays as the damage let
// pass. A goblin warrior on 5,8 beside the wizard on 5,9, both the wizard and its companion on 5,7 knowing Hellish
// Rebuke.

private val PLAYER = ActorId.PLAYER

private val REBUKING = Reaction.Cast(HELLISH_REBUKE.id, Spell.Level.of(1))

private fun theGoblinBetweenTwoRebukers(): DndState {
    val wizard = aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20)
    return anArena(wizard to Square(5, 9), aGoblin() to Square(5, 8), asACompanion(wizard) to Square(5, 7))
}

private val NOTHING = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

class StrikeBackCheckedTest {
    @Test
    fun `the companion rebuking for the wizard's damage lets the damage pass`() {
        // Given
        val fight = theGoblinBetweenTwoRebukers()
        val expected = NOTHING

        // When
        val result = ARENA_RULES.runFrame(DndFrame.React(ALLY, REBUKING, Trigger.Damaged(PLAYER, GOBLIN, 6)), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rebuking for no damage lets it pass`() {
        // Given
        val fight = theGoblinBetweenTwoRebukers()
        val expected = NOTHING

        // When
        val result = ARENA_RULES.runFrame(DndFrame.React(PLAYER, REBUKING, Trigger.Damaged(PLAYER, GOBLIN, 0)), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage offers no strike back`() {
        // Given
        val fight = theGoblinBetweenTwoRebukers()
        val expected = NOTHING

        // When
        val result = ARENA_RULES.runFrame(DndFrame.OfferReaction(Trigger.Damaged(PLAYER, GOBLIN, 0)), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }
}
