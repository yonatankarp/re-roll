package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Acid Arrow's miss: half the 4d4 (more for a higher slot) all told, rounded down, and no acid left behind; a miss kept
// after Heroic Inspiration is offered deals nothing.

class AcidArrowMissTest {
    @Test
    fun `a miss deals half of a 4d4 of 10`() {
        // Given
        val fight = theWizardAimingAcid()
        val expected = acidArrowPaid() + acidArrowRolled(5, 10, A_MISS) + damagedBy(GOBLIN, 5, DamageType.Acid)

        // When
        val actual = fight.played(castingAcidArrowAtTheGoblin(), 5, 1, 2, 3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half of a 4d4 of 5 is rounded down to 2`() {
        // Given
        val fight = theWizardAimingAcid()
        val expected = acidArrowPaid() + acidArrowRolled(5, 10, A_MISS) + damagedBy(GOBLIN, 2, DamageType.Acid)

        // When
        val actual = fight.played(castingAcidArrowAtTheGoblin(), 5, 1, 1, 1, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 3 slot a miss deals half its 5d4`() {
        // Given
        val fight = theWizardAimingAcid(aWizard(5))
        val expected = acidArrowPaid(3) + acidArrowRolled(5, 11, A_MISS) + damagedBy(GOBLIN, 7, DamageType.Acid)

        // When
        val actual = fight.played(castingAcidArrowAtTheGoblin(slot = 3), 5, 1, 2, 3, 4, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard with heroic inspiration is asked first, and nothing is dealt yet`() {
        // Given
        val fight = theWizardAimingAcid(aWizard(3).copy(heroicInspiration = true))
        val expected = acidArrowPaid() + acidArrowRolled(5, 10, A_MISS)

        // When
        val actual = fight.played(castingAcidArrowAtTheGoblin(), 5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the miss kept rather than rerolled deals nothing`() {
        // Given
        val fight = theWizardAimingAcid(aWizard(3).copy(heroicInspiration = true))
        val expected = emptyList<Any>()

        // When
        val actual = fight.played(DndFrame.KeepTheMiss(ActorId.PLAYER, GOBLIN)).events

        // Then
        assertEquals(expected, actual)
    }
}
