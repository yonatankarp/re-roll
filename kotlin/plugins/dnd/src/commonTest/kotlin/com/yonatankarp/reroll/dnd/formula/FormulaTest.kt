package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.formula.Formula.Term
import com.yonatankarp.reroll.dnd.formula.Formula.Term.ClassLevel.Portion
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.cleric
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.fighter
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.rogue
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.wizard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d5.ts (evaluateFormula over FormulaSchema).
class FormulaTest {
    private fun of(vararg terms: Term) = Formula(0, terms.toList(), null)

    @Test
    fun anAbilityTermAddsThatAbilitysModifierAndNoOther() {
        // Given: one score changed at a time; the others are 13, 7, 16, 4, 21 and 11 in the rules' order
        val scores = listOf(1, 2, 3, 8, 9, 10, 11, 12, 15, 19, 20, 29, 30)
        val modifiers = listOf(-5, -4, -4, -1, -1, 0, 0, 1, 2, 4, 5, 9, 10)
        val others = listOf(13, 7, 16, 4, 21, 11)
        val table = Ability.entries.flatMap { ability ->
            scores.zip(modifiers) { score, modifier ->
                val values = others.toMutableList().also { it[ability.ordinal] = score }
                val numbers = FakeNumbers(
                    abilities = abilityScores(values[0], values[1], values[2], values[3], values[4], values[5]),
                )
                Triple(ability, numbers, modifier)
            }
        }
        val expected = table.map { (_, _, modifier) -> modifier }

        // When
        val actual = table.map { (ability, numbers, _) -> of(Term.AbilityMod(ability)).evaluate(numbers) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theProficiencyTermAddsTheCreaturesBonusEachTimeItIsWritten() {
        // Given: 1 plus proficiency twice, at least 6, for proficiency +2 to +9
        val formula = Formula(1, listOf(Term.Proficiency, Term.Proficiency), 6)
        val table = listOf(2 to 6, 3 to 7, 4 to 9, 5 to 11, 6 to 13, 7 to 15, 8 to 17, 9 to 19)
        val expected = table.map { (_, value) -> value }

        // When
        val actual = table.map { (bonus, _) -> formula.evaluate(FakeNumbers(proficiency = bonus)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aClassLevelIsTakenWholeOrHalfRoundedUpThenMultiplied() {
        // Given: Fighter levels 0 to 20 beside 7 Cleric levels; whole, five times, half rounded up, half three times
        val terms = listOf(
            Term.ClassLevel(fighter, Portion.Whole, 1),
            Term.ClassLevel(fighter, Portion.Whole, 5),
            Term.ClassLevel(fighter, Portion.HalfRoundedUp, 1),
            Term.ClassLevel(fighter, Portion.HalfRoundedUp, 3),
        )
        val table = listOf(
            mapOf(cleric to 7) to listOf(0, 0, 0, 0),
            mapOf(fighter to 1, cleric to 7) to listOf(1, 5, 1, 3),
            mapOf(fighter to 2, cleric to 7) to listOf(2, 10, 1, 3),
            mapOf(fighter to 3, cleric to 7) to listOf(3, 15, 2, 6),
            mapOf(fighter to 4, cleric to 7) to listOf(4, 20, 2, 6),
            mapOf(fighter to 5, cleric to 7) to listOf(5, 25, 3, 9),
            mapOf(fighter to 6, cleric to 7) to listOf(6, 30, 3, 9),
            mapOf(fighter to 7, cleric to 7) to listOf(7, 35, 4, 12),
            mapOf(fighter to 8, cleric to 7) to listOf(8, 40, 4, 12),
            mapOf(fighter to 9, cleric to 7) to listOf(9, 45, 5, 15),
            mapOf(fighter to 10, cleric to 7) to listOf(10, 50, 5, 15),
            mapOf(fighter to 11, cleric to 7) to listOf(11, 55, 6, 18),
            mapOf(fighter to 12, cleric to 7) to listOf(12, 60, 6, 18),
            mapOf(fighter to 13, cleric to 7) to listOf(13, 65, 7, 21),
            mapOf(fighter to 14, cleric to 7) to listOf(14, 70, 7, 21),
            mapOf(fighter to 15, cleric to 7) to listOf(15, 75, 8, 24),
            mapOf(fighter to 16, cleric to 7) to listOf(16, 80, 8, 24),
            mapOf(fighter to 17, cleric to 7) to listOf(17, 85, 9, 27),
            mapOf(fighter to 18, cleric to 7) to listOf(18, 90, 9, 27),
            mapOf(fighter to 19, cleric to 7) to listOf(19, 95, 10, 30),
            mapOf(fighter to 20, cleric to 7) to listOf(20, 100, 10, 30),
        )
        val expected = table.map { (_, values) -> values }

        // When
        val actual = table.map { (levels, _) -> terms.map { of(it).evaluate(FakeNumbers(classLevels = levels)) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aScalingTermAddsItsValueOrNothingWhenTheCreatureHasNone() {
        // Given
        val numbers = FakeNumbers(
            scaling = mapOf(
                ScalingKey.of("secondWind") to 2,
                ScalingKey.of("actionSurge") to 1,
                ScalingKey.of("channelDivinity") to 3,
                ScalingKey.of("zero") to 0,
            ),
        )
        val table = listOf("secondWind" to 2, "actionSurge" to 1, "channelDivinity" to 3, "zero" to 0, "divineSpark" to 0)
        val expected = table.map { (_, value) -> value }

        // When
        val actual = table.map { (key, _) -> of(Term.Scaling(ScalingKey.of(key))).evaluate(numbers) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theSpellSaveDcTermAddsTheCreaturesDc() {
        // Given: -2 plus the DC, at least 10, for the DCs TypeScript's spellSaveDc gives its five creatures
        val formula = Formula(-2, listOf(Term.SpellSaveDc), 10)
        val table = listOf(13 to 11, 14 to 12, 9 to 10, 10 to 10, 21 to 19)
        val expected = table.map { (_, value) -> value }

        // When
        val actual = table.map { (dc, _) -> formula.evaluate(FakeNumbers(spellSaveDc = dc)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theBaseAndEveryTermAddUpAndTheMinimumComesLast() {
        // Given: STR 16, DEX 8, CON 14, INT 6, WIS 17, CHA 3, proficiency +3, DC 14, Fighter 3, Cleric 5, Wizard 1
        val numbers = FakeNumbers(
            abilities = abilityScores(16, 8, 14, 6, 17, 3),
            proficiency = 3,
            spellSaveDc = 14,
            classLevels = mapOf(fighter to 3, cleric to 5, wizard to 1),
            scaling = mapOf(ScalingKey.of("secondWind") to 2, ScalingKey.of("channelDivinity") to 2),
        )
        val strength = Term.AbilityMod(Ability.Strength)
        val intelligence = Term.AbilityMod(Ability.Intelligence)
        val wisdom = Term.AbilityMod(Ability.Wisdom)
        val charisma = Term.AbilityMod(Ability.Charisma)
        val table = listOf(
            Formula(0, emptyList(), null) to 0,
            Formula(7, emptyList(), null) to 7,
            Formula(-4, emptyList(), null) to -4,
            Formula(1, listOf(strength, Term.Proficiency), null) to 7,
            Formula(0, listOf(Term.Proficiency), null) to 3,
            Formula(0, listOf(Term.SpellSaveDc), null) to 14,
            Formula(0, listOf(charisma), null) to -4,
            Formula(0, listOf(charisma), 1) to 1,
            Formula(0, listOf(charisma), -10) to -4,
            Formula(0, listOf(charisma), -4) to -4,
            Formula(0, listOf(wisdom), 1) to 3,
            Formula(0, listOf(wisdom), 3) to 3,
            Formula(0, listOf(wisdom), 4) to 4,
            Formula(2, listOf(charisma, intelligence), 0) to 0,
            Formula(10, emptyList(), 3) to 10,
            Formula(0, emptyList(), 5) to 5,
            Formula(
                1,
                listOf(
                    wisdom,
                    Term.Proficiency,
                    Term.ClassLevel(cleric, Portion.Whole, 5),
                    Term.ClassLevel(wizard, Portion.HalfRoundedUp, 1),
                    Term.Scaling(ScalingKey.of("secondWind")),
                    Term.SpellSaveDc,
                ),
                null,
            ) to 49,
            Formula(0, listOf(Term.Proficiency, Term.Proficiency), null) to 6,
            Formula(3, listOf(Term.ClassLevel(rogue, Portion.Whole, 1), Term.Scaling(ScalingKey.of("rages"))), null) to 3,
        )
        val expected = table.map { (_, value) -> value }

        // When
        val actual = table.map { (formula, _) -> formula.evaluate(numbers) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theShippedFormulasComeToWhatTheTypeScriptGameGivesForEachPregen() {
        // Given: for the level 3 fighter, cleric and wizard
        val table = listOf(
            SrdFormulas.secondWindUses to listOf(2, 0, 0),
            SrdFormulas.secondWindBonus to listOf(3, 0, 0),
            SrdFormulas.actionSurgeUses to listOf(1, 0, 0),
            SrdFormulas.divineOrderBonus to listOf(1, 3, 1),
            SrdFormulas.channelDivinityUses to listOf(0, 2, 0),
            SrdFormulas.channelDivinityDc to listOf(10, 13, 13),
            SrdFormulas.preserveLifeBonus to listOf(0, 15, 0),
            SrdFormulas.arcaneRecoveryLevels to listOf(0, 0, 2),
            SrdFormulas.defenseBonus to listOf(1, 1, 1),
            SrdFormulas.alertBonus to listOf(2, 2, 2),
            SrdFormulas.goblinBonus to listOf(2, 2, 2),
        )
        val creatures = listOf(SrdFormulas.fighter3, SrdFormulas.cleric3, SrdFormulas.wizard3)
        val expected = table.map { (_, values) -> values }

        // When
        val actual = table.map { (formula, _) -> creatures.map(formula::evaluate) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theTermsAreKeptAsTheyWereGiven() {
        // Given
        val terms = mutableListOf<Term>(Term.Proficiency)
        val formula = Formula(0, terms, null)
        terms += Term.Proficiency
        val expected = 2

        // When
        val actual = formula.evaluate(FakeNumbers(proficiency = 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aClassLevelCountedNoTimesOrFewerCannotBeBuilt() {
        // Given
        val table = listOf(
            0 to "A class level is counted at least once, not 0 times",
            -1 to "A class level is counted at least once, not -1 times",
            Int.MIN_VALUE to "A class level is counted at least once, not -2147483648 times",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (times, _) ->
            assertFailsWith<IllegalArgumentException> { Term.ClassLevel(fighter, Portion.Whole, times) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
