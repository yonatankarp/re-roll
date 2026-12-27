package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.A_COMMANDING_FEAT
import com.yonatankarp.reroll.dnd.feature.INNATE_SORCERY
import com.yonatankarp.reroll.dnd.feature.RAGE
import com.yonatankarp.reroll.dnd.spellcasting.AID
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CHROMATIC_ORB
import com.yonatankarp.reroll.dnd.spellcasting.COMMAND
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.LESSER_RESTORATION
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import kotlin.test.Test
import kotlin.test.assertEquals

// Which class a character's feature comes from, and which spells are a class's: those answered at its levels, and
// those the features its levels grant keep prepared, but not those a feat's feature does.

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

    @Test
    fun `a draconic sorcerer's sorcerer spells are those answered at its levels and its draconic spells`() {
        // Given
        val expected = setOf(FIRE_BOLT.id, RAY_OF_FROST.id, MAGIC_MISSILE.id, CHROMATIC_ORB.id, COMMAND.id)

        // When
        val actual = draconicSorcerer().built().spellsOf(SORCERER.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell a feat taken at a sorcerer level keeps prepared is no sorcerer spell`() {
        // Given
        val expected = setOf(FIRE_BOLT.id, RAY_OF_FROST.id, MAGIC_MISSILE.id)

        // When
        val actual = sorcererTaking(A_COMMANDING_FEAT).built().spellsOf(SORCERER.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer that went on as a life cleric has its domain spells as cleric spells`() {
        // Given
        val expected = setOf(AID.id, BLESS.id, CURE_WOUNDS.id, LESSER_RESTORATION.id)

        // When
        val actual = sorcererThenLifeCleric().built().spellsOf(CLERIC.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer that went on as a life cleric has no domain spell as a sorcerer spell`() {
        // Given
        val expected = setOf(FIRE_BOLT.id, RAY_OF_FROST.id, MAGIC_MISSILE.id)

        // When
        val actual = sorcererThenLifeCleric().built().spellsOf(SORCERER.id)

        // Then
        assertEquals(expected, actual)
    }
}
