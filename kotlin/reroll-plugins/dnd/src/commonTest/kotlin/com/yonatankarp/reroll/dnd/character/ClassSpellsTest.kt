package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.INNATE_SORCERY
import com.yonatankarp.reroll.dnd.feature.RAGE
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import kotlin.test.Test
import kotlin.test.assertEquals

// Which class a character's feature comes from, and which spells are a class's: those answered at its levels.

class ClassSpellsTest {
    @Test
    fun `innate sorcery comes from the sorcerer level a wizard went on to`() {
        // Given
        val expected = SORCERER.id

        // When
        val actual = wizardThenSorcerer().built().classGranting(INNATE_SORCERY.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature the character does not have comes from no class`() {
        // Given
        val expected = null

        // When
        val actual = sorcererFromTheWizard().built().classGranting(RAGE.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer that went on as a wizard has the spells answered at its sorcerer level as sorcerer spells`() {
        // Given
        val expected = setOf(FIRE_BOLT.id, MAGIC_MISSILE.id)

        // When
        val actual = sorcererThenWizard().built().spellsAnsweredAt(SORCERER.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its wizard spells are those answered at its wizard level`() {
        // Given
        val expected = setOf(RAY_OF_FROST.id)

        // When
        val actual = sorcererThenWizard().built().spellsAnsweredAt(WIZARD.id)

        // Then
        assertEquals(expected, actual)
    }
}
