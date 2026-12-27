package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.classId
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import kotlin.test.Test
import kotlin.test.assertEquals

// What each modifier adds to the numbers a creature's effects fold together. One test for each kind that adds to one,
// and one for every kind that adds to none, whose own rule is read by its kind.

private val A_CLASS = classId("srd52:class/sorcerer")

private val ADDING_NOTHING = listOf(
    Modifier.NoHealing,
    Modifier.NoOpportunityAttacks,
    Modifier.OpenToTheNextAttack,
    Modifier.AdvantageOnChecks,
    Modifier.AdvantageOnItsNextAttack,
    Modifier.DisadvantageOnItsNextAttack,
    Modifier.Slowed,
    Modifier.CannotMove,
    Modifier.Halted,
    Modifier.DamageAtTurnEnd(DiceExpression.of("1d6"), DamageType.Fire),
    Modifier.Marked(DiceExpression.of("1d6"), DamageType.Force),
    Modifier.DamageBonus(Ability.Strength, 2),
    Modifier.AdvantageOnChecksWith(Ability.Strength),
    Modifier.AdvantageOnSavesWith(Ability.Strength),
    Modifier.NoSpells,
    Modifier.AdvantageOnSpellAttacksOf(A_CLASS),
    Modifier.SpellSaveDcBonusFor(A_CLASS, 1),
)

class ModifierSummaryTest {
    @Test
    fun `adding dice adds them to rolls of their kind`() {
        // Given
        val bonus = RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4"))
        val expected = ModifierSummary(rolls = bonus)

        // When
        val actual = Modifier.Adds(bonus).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an Armor Class base adds the base it sets without armour`() {
        // Given
        val expected = ModifierSummary(armorClassBase = 13)

        // When
        val actual = Modifier.ArmorClassBase(13).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an Armor Class bonus adds its bonus to Armor Class`() {
        // Given
        val expected = ModifierSummary(armorClassBonus = 2)

        // When
        val actual = Modifier.ArmorClassBonus(2).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Hit Point maximum bonus adds its bonus to the maximum`() {
        // Given
        val expected = ModifierSummary(maxHpBonus = 5)

        // When
        val actual = Modifier.MaxHpBonus(5).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Resistance adds the damage type it resists`() {
        // Given
        val expected = ModifierSummary(resists = DamageType.Bludgeoning)

        // When
        val actual = Modifier.Resists(DamageType.Bludgeoning).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every other modifier adds to none of the numbers`() {
        // Given
        val expected = List(ADDING_NOTHING.size) { ModifierSummary() }

        // When
        val actual = ADDING_NOTHING.map { it.summary }

        // Then
        assertEquals(expected, actual)
    }
}
