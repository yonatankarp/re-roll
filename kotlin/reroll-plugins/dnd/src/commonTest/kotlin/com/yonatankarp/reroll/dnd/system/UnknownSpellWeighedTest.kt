package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The party's judge, asked what a spell the caster doesn't know is worth, as only a damaged save asks, refuses to weigh
// it in the rules' words. The wizard, knowing only Hellish Rebuke, on 5,9; a goblin warrior beside it on 5,8.

class UnknownSpellWeighedTest {
    @Test
    fun `magic missile the wizard doesn't know is refused, not weighed`() {
        // Given
        val fight = anArena(aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20) to Square(5, 9), aGoblin() to Square(5, 8))
        val darts = TurnChoice.Cast(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)))
        val expected = "player knows no spell $MAGIC_MISSILE_ID"

        // When
        val actual = assertFailsWith<Refusal> { fight.worthOfTheTurns(darts) }.message

        // Then
        assertEquals(expected, actual)
    }
}
