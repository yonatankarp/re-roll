package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import kotlin.test.Test
import kotlin.test.assertEquals

// A tiefling fighter of the infernal legacy, Wisdom 16 and Charisma 12: the Fire Bolt its legacy gives, and the ability it
// casts it with. A tiefling wizard, Intelligence 16 and Charisma 12, casts its legacy's spell with the Charisma chosen for
// it and its wizard spells with Intelligence: save DC 11 against 13 at proficiency +2.
class InfernalLegacyTest {
    private fun anInfernalFighter(vararg answers: CharacterBuild.Answer) = Character(
        buildOf(
            abilityScores(intelligence = 8, wisdom = 16, charisma = 12),
            levels = listOf(level(FIGHTER, lineage(INFERNAL_LEGACY), *answers)),
            species = TIEFLING,
        ).built(),
        emptyList(),
    )

    @Test
    fun `it knows its legacy's Fire Bolt`() {
        // Given
        val tiefling = buildOf(levels = listOf(level(FIGHTER, lineage(INFERNAL_LEGACY))), species = TIEFLING).built()
        val expected = listOf(FIRE_BOLT)

        // When
        val actual = tiefling.spells

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it casts with the Charisma chosen for its species' spells, though its Wisdom is higher`() {
        // Given
        val tiefling = anInfernalFighter(spellAbility(Charisma))
        val expected = Charisma

        // When
        val actual = tiefling.spellAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no ability chosen, it casts with its best of Intelligence, Wisdom and Charisma`() {
        // Given
        val tiefling = anInfernalFighter()
        val expected = Wisdom

        // When
        val actual = tiefling.spellAbility

        // Then
        assertEquals(expected, actual)
    }

    private fun anInfernalWizard() = Character(
        buildOf(
            abilityScores(intelligence = 16, charisma = 12),
            levels = listOf(level(WIZARD, lineage(INFERNAL_LEGACY), spellAbility(Charisma), spells(RAY_OF_FROST))),
            species = TIEFLING,
        ).built(),
        emptyList(),
    )

    @Test
    fun `a wizard's legacy spell has the save DC of the Charisma chosen for it, not its Intelligence`() {
        // Given
        val expected = 11

        // When
        val actual = anInfernalWizard().spellSaveDcFor(FIRE_BOLT.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard's own spell keeps the save DC of its Intelligence`() {
        // Given
        val expected = 13

        // When
        val actual = anInfernalWizard().spellSaveDcFor(RAY_OF_FROST.id)

        // Then
        assertEquals(expected, actual)
    }
}
