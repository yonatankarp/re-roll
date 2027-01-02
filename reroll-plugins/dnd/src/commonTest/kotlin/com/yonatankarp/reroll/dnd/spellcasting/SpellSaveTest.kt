package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.FakeNumbers
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Spells saved against: Sacred Flame (a Dexterity save or 1d8 Radiant, 1d8 more at each tier), and what such a spell
// cannot be built as, or its foes kept as.

class SpellSaveTest {
    @Test
    fun `sacred flame cast by a caster from level 5 rolls two d8`() {
        // Given
        val dice = SeededDice(RngState.fromSeed("roll-0"))
        val expected = "d8,d8"

        // When
        SACRED_FLAME.failedSaveDamage.damageAt(CantripTier.FromFive).amount.roll(FakeNumbers(), dice, times = 1)
        val actual = dice.rolls.joinToString(",") { "d${it.below}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sacred flame cast below level 5 rolls one d8`() {
        // Given
        val dice = SeededDice(RngState.fromSeed("roll-0"))
        val expected = "d8"

        // When
        SACRED_FLAME.failedSaveDamage.damageAt(CantripTier.BelowFive).amount.roll(FakeNumbers(), dice, times = 1)
        val actual = dice.rolls.joinToString(",") { "d${it.below}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a levelled spell saved against that grows with its caster cannot be built`() {
        // Given
        val expected = "Only a cantrip grows with its caster's level"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Spell(
                testSpellId("levelled-flame"), Spell.Level.of(1), 60,
                Spell.Resolution.Save(
                    Ability.Dexterity,
                    Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("1d8"), DamageType.Radiant, DiceExpression.of("1d8")),
                ),
            )
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `foes kept within less than 5 feet of each other cannot be kept so`() {
        // Given
        val expected = "Targets kept within reach of each other are kept at least 5 feet off, not 3"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Spell.Resolution.Save.Together.WithinEachOther(3) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cone or a line smaller than a square is refused, by its length or its width`() {
        // Given
        val expected = listOf("A cone is at least 5 feet long, not 4", "A line is at least 5 feet long, not 4", "A line is at least 5 feet wide, not 4")

        // When
        val actual = listOf(
            assertFailsWith<IllegalArgumentException> { Spell.Resolution.Save.Cone(4) },
            assertFailsWith<IllegalArgumentException> { Spell.Resolution.Save.Line(4, 5) },
            assertFailsWith<IllegalArgumentException> { Spell.Resolution.Save.Line(5, 4) },
        ).map { it.message }

        // Then
        assertEquals(expected, actual)
    }
}
