package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic.Ward
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A spell's ward: a base Armor Class of 10 or more (Mage Armor's 13), or a raise of 1 or more (Shield's 5).

class SpellWardTest {
    @Test
    fun `a base armor class below the 10 of no armour cannot be built`() {
        // Given
        val expected = "A base Armor Class is at least the 10 of no armour, not 9"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Ward.BaseArmorClass(9, minutes = 480) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base armor class of 10 can be built`() {
        // Given
        val expected = 10

        // When
        val actual = Ward.BaseArmorClass(10, minutes = 480).base

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raise of nothing cannot be built`() {
        // Given
        val expected = "A ward raises Armor Class by 1 or more, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Ward.RaisedArmorClass(0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raise of 1 can be built`() {
        // Given
        val expected = 1

        // When
        val actual = Ward.RaisedArmorClass(1).bonus

        // Then
        assertEquals(expected, actual)
    }
}
