package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.aMadeUpCantrip
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterSpellActionsTest {
    private fun cast(spell: Spell) = KnownAction.Id.Cast(spell.id)

    private fun castsOf(character: Character) = character.actions.filter { it.id is KnownAction.Id.Cast }

    @Test
    fun `the wizard casts its attack cantrips right after its unarmed strike`() {
        // Given
        val expected = listOf(KnownAction.Id.UnarmedStrike, cast(FIRE_BOLT), cast(RAY_OF_FROST))

        // When
        val actual = theWizard().actions.takeLast(3).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack is made at the spell attack bonus with the spells dice`() {
        // Given: Fire Bolt, plus 5 with Intelligence 17, its damage rolled once on the seed roll-0
        val scores = wizardPregen(1).built().abilities
        val expected = 5 to listOf("Fire 1:d10")

        // When
        val fireBolt = actionOf(theWizard(), cast(FIRE_BOLT))
        val actual = fireBolt.attack.bonus to rolled(fireBolt, scores)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric casts guiding bolt at plus five`() {
        // Given
        val scores = clericPregen(1).built().abilities
        val expected = 5 to listOf("Radiant 12:d6,d6,d6,d6")

        // When
        val guidingBolt = actionOf(theCleric(), cast(GUIDING_BOLT))
        val actual = guidingBolt.attack.bonus to rolled(guidingBolt, scores)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level three the cleric still casts only guiding bolt among its spells`() {
        // Given: its level 2 and 3 spells make no attack
        val expected = listOf(cast(GUIDING_BOLT))

        // When
        val actual = castsOf(theCleric(level = 3)).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level three the wizard casts acid arrow at plus five`() {
        // Given
        val scores = wizardPregen(3).built().abilities
        val expected = 5 to listOf("Acid 8:d4,d4,d4,d4")

        // When
        val acidArrow = actionOf(theWizard(level = 3), cast(ACID_ARROW))
        val actual = acidArrow.attack.bonus to rolled(acidArrow, scores)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level five a cantrip deals the damage of its next tier and a levelled spell its own`() {
        // Given: the wizard at level 5, plus 6 to hit
        val scores = wizardPregen(5).built().abilities
        val expected = listOf(
            6 to listOf("Fire 3:d10,d10"),
            6 to listOf("Cold 13:d8,d8"),
            6 to listOf("Acid 8:d4,d4,d4,d4"),
        )

        // When
        val actual = castsOf(theWizard(level = 5)).map { it.attack.bonus to rolled(it, scores) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `levels in every class count toward a cantrips tier`() {
        // Given: one Fighter level, then four Wizard levels, Fire Bolt answered at the first
        val character = aWizardWith(
            listOf(level(FIGHTER), level(WIZARD, spells(FIRE_BOLT))) + levels(WIZARD, 3),
        )
        val scores = wizardPregen(1).built().abilities
        val expected = listOf("Fire 3:d10,d10")

        // When
        val actual = rolled(actionOf(character, cast(FIRE_BOLT)), scores)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip whose upgrade is another die does not grow`() {
        // Given: a made-up cantrip of 1d10 Fire that adds 1d6 at each tier, known by the wizard at level 5
        val odd = aMadeUpCantrip("odd", "1d10", "1d6")
        val character = aWizardWith(listOf(level(WIZARD, spells(odd))) + levels(WIZARD, 4))
        val scores = wizardPregen(1).built().abilities
        val expected = listOf("Fire 1:d10")

        // When
        val actual = rolled(actionOf(character, cast(odd)), scores)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell answered twice is cast as one action`() {
        // Given: Fire Bolt answered again at level 2, with Acid Arrow
        val character = aWizardWith(listOf(wizardFirstLevel, level(WIZARD, spells(FIRE_BOLT, ACID_ARROW))))
        val expected = listOf(cast(FIRE_BOLT), cast(RAY_OF_FROST), cast(ACID_ARROW))

        // When
        val actual = castsOf(character).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour the character is not trained with keeps it from casting`() {
        // Given: the wizard in leather
        val wizard = theWizard(gear = listOf(dagger, leather))
        val expected = emptyList<KnownAction>()

        // When
        val actual = castsOf(wizard)

        // Then
        assertEquals(expected, actual)
    }
}
