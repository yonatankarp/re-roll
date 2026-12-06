package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.spellcasting.FULL_CASTER
import com.yonatankarp.reroll.dnd.spellcasting.slots
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterBuildSpellSlotsTest {
    @Test
    fun `a warlock has its pact magic slots`() {
        // Given
        val expected = slots(1)

        // When
        val actual = anAcolyte(levels(WARLOCK, 1)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 warlock has two second level slots and no first`() {
        // Given
        val expected = slots(0, 2)

        // When
        val actual = anAcolyte(levels(WARLOCK, 3)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 20 cleric has the slots of its own table`() {
        // Given
        val expected = FULL_CASTER.last()

        // When
        val actual = anAcolyte(levels(CLERIC, 20)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two spellcasting classes add their levels on the multiclass table`() {
        // Given
        val expected = slots(4, 2)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 1, WIZARD to 2)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one spellcasting class among others has the slots of its own level`() {
        // Given
        val expected = slots(3)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 1, FIGHTER to 1, CLERIC to 1)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class without slots adds nothing to the multiclass table`() {
        // Given
        val expected = slots(3)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 1, FIGHTER to 1, WIZARD to 1)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `slots outlast a later level that gives none`() {
        // Given
        val expected = slots(3)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 2, FIGHTER to 1)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paladin adds half its levels to a cleric on the multiclass table`() {
        // Given
        val expected = slots(4, 2)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 1, PALADIN to 3)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paladin and a ranger add half their levels each`() {
        // Given
        val expected = slots(3)

        // When
        val actual = anAcolyte(levelsIn(PALADIN to 2, RANGER to 2)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric and a paladin of ten levels each cast as a level 15 caster`() {
        // Given
        val expected = slots(4, 3, 3, 3, 2, 1, 1, 1)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 10, PALADIN to 10)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue adds nothing to a wizard`() {
        // Given
        val expected = slots(2)

        // When
        val actual = anAcolyte(levelsIn(ROGUE to 1, WIZARD to 1)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pact magic is no caster for the multiclass table so the last slots given stand`() {
        // Given
        val expected = slots(2)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 1, WARLOCK to 2)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric level taken after two of warlock gives the cleric slots`() {
        // Given
        val expected = slots(2)

        // When
        val actual = anAcolyte(levelsIn(WARLOCK to 2, CLERIC to 1)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two spellcasting classes use the multiclass table without the warlock`() {
        // Given
        val expected = slots(3)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 1, WIZARD to 1, WARLOCK to 2)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a warlock taken last leaves its pact magic slots`() {
        // Given
        val expected = slots(0, 2)

        // When
        val actual = anAcolyte(levelsIn(CLERIC to 1, WARLOCK to 3)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a warlock level after two of paladin leaves one pact magic slot`() {
        // Given
        val expected = slots(1)

        // When
        val actual = anAcolyte(levelsIn(PALADIN to 2, WARLOCK to 1)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `five warlock levels after one of sorcerer leave two third level slots`() {
        // Given
        val expected = slots(0, 0, 2)

        // When
        val actual = anAcolyte(levelsIn(SORCERER to 1, WARLOCK to 5)).built().spellSlots

        // Then
        assertEquals(expected, actual)
    }
}
