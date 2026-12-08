package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals

// What Acid Arrow's hit deals and leaves: the 4d4 (more for a higher slot) and then its acid on the goblin, still there
// once the goblin drops, never doubled by a Critical Hit.

class AcidArrowHitTest {
    @Test
    fun `a hit deals its 4d4 and then leaves 2d4 of acid`() {
        // Given
        val fight = theWizardAimingAcid()
        val expected = acidArrowPaid() + acidArrowRolled(12, 17, A_HIT) + damagedBy(GOBLIN, 5, DamageType.Acid) + acidOnTheGoblin()

        // When
        val actual = fight.played(castingAcidArrowAtTheGoblin(), 12, 1, 1, 2, 1).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit doubles the 4d4 but leaves the same 2d4`() {
        // Given
        val fight = theWizardAimingAcid(goblinHp = 30)
        val expected = acidArrowPaid() + acidArrowRolled(20, 25, A_CRITICAL_HIT) + damagedBy(GOBLIN, 14, DamageType.Acid, critical = true) +
            acidOnTheGoblin()

        // When
        val actual = fight.played(castingAcidArrowAtTheGoblin(), 20, 1, 2, 3, 4, 1, 1, 1, 1).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 3 slot it deals 5d4 and leaves 3d4`() {
        // Given
        val fight = theWizardAimingAcid(aWizard(5))
        val expected = acidArrowPaid(3) + acidArrowRolled(12, 18, A_HIT) + damagedBy(GOBLIN, 6, DamageType.Acid) + acidOnTheGoblin("3d4")

        // When
        val actual = fight.played(castingAcidArrowAtTheGoblin(slot = 3), 12, 1, 1, 2, 1, 1).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the hit drops is left the acid all the same`() {
        // Given
        val fight = theWizardAimingAcid(goblinHp = 2, others = arrayOf(aGoblin(GOBLIN_2) to Square(9, 1)))
        val expected = acidArrowPaid() + acidArrowRolled(12, 17, A_HIT) + damagedBy(GOBLIN, 5, DamageType.Acid) + defeated(GOBLIN) +
            acidOnTheGoblin()

        // When
        val actual = fight.played(castingAcidArrowAtTheGoblin(), 12, 1, 1, 2, 1).events

        // Then
        assertEquals(expected, actual)
    }
}
