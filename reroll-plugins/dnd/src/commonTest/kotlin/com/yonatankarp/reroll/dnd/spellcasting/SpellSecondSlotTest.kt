package com.yonatankarp.reroll.dnd.spellcasting

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A second slot is spent only where the spell's own is: a levelled spell cast on its caster's turn, never a ritual, a
// Reaction or a spell attack, whose casts spend one slot.

private const val REFUSED = "Only a levelled spell cast on the turn, neither a ritual nor a spell attack, spends a second slot"

class SpellSecondSlotTest {
    @Test
    fun `a ritual spending a second slot cannot be made`() {
        // Given
        val expected = REFUSED

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Spell(spellId("x"), Spell.Level.of(1), 5, MAGE_ARMOR.resolves, ritual = true, alsoSpends = Spell.Level.of(1))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction spending a second slot cannot be made`() {
        // Given
        val expected = REFUSED

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Spell(spellId("x"), Spell.Level.of(1), SHIELD.range, SHIELD.resolves, Spell.CastingTime.Reaction, alsoSpends = Spell.Level.of(1))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack spending a second slot cannot be made`() {
        // Given
        val expected = REFUSED

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Spell(spellId("x"), Spell.Level.of(1), GUIDING_BOLT.range, GUIDING_BOLT.resolves, alsoSpends = Spell.Level.of(1))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip spending a second slot cannot be made`() {
        // Given
        val expected = REFUSED

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Spell(spellId("x"), Spell.Level.of(0), 5, MAGE_ARMOR.resolves, alsoSpends = Spell.Level.of(1))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
