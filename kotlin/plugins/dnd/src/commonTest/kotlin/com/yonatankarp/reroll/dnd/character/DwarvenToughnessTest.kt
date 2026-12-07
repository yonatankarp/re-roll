package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.abilityScores
import kotlin.test.Test
import kotlin.test.assertEquals

// A dwarf's Hit Point maximum: one more than its class and Constitution give at each of its levels.
class DwarvenToughnessTest {
    @Test
    fun `a dwarf fighter of three levels with Constitution 14 has 31 Hit Points, three more than another species`() {
        // Given
        val dwarf = buildOf(abilityScores(strength = 15, constitution = 14), levels = levels(FIGHTER, 3), species = DWARF)
        val expected = 31

        // When
        val actual = dwarf.built().maxHp

        // Then
        assertEquals(expected, actual)
    }
}
