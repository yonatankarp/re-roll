package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// Classes, species, backgrounds and feats are named once by the content, so the same content read twice is the same, and a
// sheet replayed on it asks the same.
class ContentSamenessTest {
    /** [background] read again from the content, as a new run reads it. */
    private fun readAgain(background: Background) =
        Background(background.id, background.abilities, background.skills, background.feat?.let(::readAgain), background.tool)

    /** [feat] read again from the content. */
    private fun readAgain(feat: Feat) = Feat(feat.id, feat.grant, feat.choices, feat.teachesSpells)

    /** [species] read again from the content. */
    private fun readAgain(species: Species) = Species(species.id, species.speed, species.traits, species.choices)

    @Test
    fun `a species read twice is the same species`() {
        // Given
        val expected = ORC

        // When
        val actual = readAgain(ORC)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two species are told apart by their ids`() {
        // Given
        val expected = HALFLING

        // When
        val actual = Species(ORC.id, HALFLING.speed)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a background read twice is the same background`() {
        // Given
        val expected = SAGE

        // When
        val actual = readAgain(SAGE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two backgrounds are told apart by their ids`() {
        // Given
        val expected = SOLDIER

        // When
        val actual = Background(CRIMINAL.id, SOLDIER.abilities, SOLDIER.skills, SOLDIER.feat, SOLDIER.tool)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a feat read twice is the same feat`() {
        // Given
        val expected = SAVAGE_ATTACKER

        // When
        val actual = readAgain(SAVAGE_ATTACKER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two feats are told apart by their ids`() {
        // Given
        val expected = ALERT

        // When
        val actual = Feat(SAVAGE_ATTACKER.id, ALERT.grant)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a sheet replayed on the same content read again asks the same, changing the same`() {
        // Given
        val again = DndSystem(
            aRulebookMakingHeroes(
                classes = listOf(CLERIC, FIGHTER, ROGUE, WIZARD),
                species = listOf(HALFLING, ORC).map(::readAgain),
                backgrounds = listOf(ACOLYTE, CRIMINAL, SAGE, SOLDIER).map(::readAgain),
            ),
        )
        val answers = arrayOf(readyHero(ROGUE), "species:${ORC.id}", "background:${SAGE.id}")
        val expected = theSheetDecisionAfter(*answers, rules = DndSystem(aRulebookMakingHeroes()))

        // When
        val actual = theSheetDecisionAfter(*answers, rules = again)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class read twice is the same class`() {
        // Given
        val expected = WIZARD

        // When
        val actual = characterClass(WIZARD.id.toString())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two classes are told apart by their ids`() {
        // Given
        val expected = WIZARD

        // When
        val actual = characterClass(CLERIC.id.toString())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a ready hero's start replayed with its class read again is the same frame`() {
        // Given
        val expected = DndFrame.StartSheet(WIZARD)

        // When
        val actual = DndFrame.StartSheet(characterClass(WIZARD.id.toString()))

        // Then
        assertEquals(expected, actual)
    }
}
