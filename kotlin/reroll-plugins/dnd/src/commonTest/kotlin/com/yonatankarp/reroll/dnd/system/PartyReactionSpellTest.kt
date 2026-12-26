package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell cast with the Reaction spends nothing of a turn the party weighs, so offered on a turn it is never taken
// there. The wizard, knowing only Hellish Rebuke, on 5,9; a goblin warrior beside it on 5,8.

private val PLAYER = ActorId.PLAYER

class PartyReactionSpellTest {
    @Test
    fun `a rebuke offered on the wizard's turn is passed over`() {
        // Given
        val fight = anArena(aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20) to Square(5, 9), aGoblin() to Square(5, 8))
        val rebuke = TurnChoice.Cast(HELLISH_REBUKE.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)))
        val expected = TurnChoice.Pass

        // When
        val actual = fight.partyTurn(TurnOf(PLAYER, listOf(rebuke, TurnChoice.Pass)), PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
