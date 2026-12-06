package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterSpellActionsTest {
    private val wizardScores5 = wizardPregen(5).built().abilities
    private val wizardScores1 = wizardPregen(1).built().abilities
    private val clericScores = clericPregen(1).built().abilities

    private fun castsOf(character: Character) = character.actions.filter { "Cast" in "${it.id}" }

    @Test
    fun `the wizard casts its attack cantrips after its unarmed strike`() {
        // Given: plus 5 to hit, each damage rolled once on the seed roll-0
        val expected = listOf(
            "UnarmedStrike +1 Bludgeoning 0:",
            "Cast(spell=srd52:spell/fire-bolt) +5 Fire 1:d10",
            "Cast(spell=srd52:spell/ray-of-frost) +5 Cold 5:d8",
        )

        // When
        val wizard = theWizard()
        val actual = wizard.actions.takeLast(3).map { described(it, wizardScores1) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric casts guiding bolt`() {
        // Given
        val expected = listOf("Cast(spell=srd52:spell/guiding-bolt) +5 Radiant 12:d6,d6,d6,d6")

        // When
        val actual = castsOf(theCleric()).map { described(it, clericScores) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level five a cantrip deals the damage of its next tier and a levelled spell its own`() {
        // Given: the wizard at level 5, plus 6 to hit
        val expected = listOf(
            "Cast(spell=srd52:spell/fire-bolt) +6 Fire 3:d10,d10",
            "Cast(spell=srd52:spell/ray-of-frost) +6 Cold 13:d8,d8",
            "Cast(spell=srd52:spell/acid-arrow) +6 Acid 8:d4,d4,d4,d4",
        )

        // When
        val actual = castsOf(theWizard(level = 5)).map { described(it, wizardScores5) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip whose upgrade is another die does not grow`() {
        // Given: a made-up cantrip of 1d10 Fire that adds 1d6 at each tier, known by the wizard at level 5
        val odd = Spell(
            spellId("made-up-odd"), Spell.Level.of(0), DiceExpression.of("1d10"), DamageType.Fire,
            DiceExpression.of("1d6"),
        )
        val character = Character(
            buildOf(
                wizardScores, SAGE, wizardIncrease,
                listOf(level(WIZARD, spells(odd))) + levels(WIZARD, 4),
            ).built(),
            HUMAN,
            WIZARD_GEAR,
        )
        val expected = listOf("Cast(spell=srd52:spell/made-up-odd) +6 Fire 1:d10")

        // When
        val actual = castsOf(character).map { described(it, wizardScores5) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip adds every die of its upgrade at each tier`() {
        // Given: a made-up cantrip of 1d6 Fire that adds 2d6 at each tier, known by the wizard at level 5
        val double = Spell(
            spellId("made-up-double"), Spell.Level.of(0), DiceExpression.of("1d6"), DamageType.Fire,
            DiceExpression.of("2d6"),
        )
        val character = Character(
            buildOf(
                wizardScores, SAGE, wizardIncrease,
                listOf(level(WIZARD, spells(double))) + levels(WIZARD, 4),
            ).built(),
            HUMAN,
            WIZARD_GEAR,
        )
        val expected = listOf("Cast(spell=srd52:spell/made-up-double) +6 Fire 6:d6,d6,d6")

        // When
        val actual = castsOf(character).map { described(it, wizardScores5) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell answered twice is cast as one action`() {
        // Given: Fire Bolt answered again at level 2, with Acid Arrow
        val character = Character(
            buildOf(
                wizardScores, SAGE, wizardIncrease,
                listOf(wizardFirstLevel, level(WIZARD, spells(FIRE_BOLT, ACID_ARROW))),
            ).built(),
            HUMAN,
            WIZARD_GEAR,
        )
        val expected = listOf("fire-bolt", "ray-of-frost", "acid-arrow").map { "Cast(spell=srd52:spell/$it)" }

        // When
        val actual = castsOf(character).map { "${it.id}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour the character is not trained with keeps it from casting`() {
        // Given: the wizard in leather
        val wizard = theWizard(gear = listOf(dagger, worn(SrdEquipment.leatherArmor)))
        val expected = emptyList<String>()

        // When
        val actual = wizard.actions.filter { "Cast" in "${it.id}" }.map { "${it.id}" }

        // Then
        assertEquals(expected, actual)
    }
}
