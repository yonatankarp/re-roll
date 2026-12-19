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
// cannot be built as.

class SpellSaveTest {
    @Test
    fun `sacred flame cast by a caster from level 5 rolls two d8`() {
        // Given
        val dice = SeededDice(RngState.fromSeed("roll-0"))
        val expected = "d8,d8"

        // When
        SACRED_FLAME.damageAt(CantripTier.FromFive).amount.roll(FakeNumbers(), dice, times = 1)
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
        SACRED_FLAME.damageAt(CantripTier.BelowFive).amount.roll(FakeNumbers(), dice, times = 1)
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
    fun `a spell saved against makes no spell attack`() {
        // Given
        val expected = "srd52:spell/sacred-flame makes no spell attack"

        // When
        val actual = assertFailsWith<IllegalStateException> { SACRED_FLAME.damageWith(Spell.Level.of(1)) }.message

        // Then
        assertEquals(expected, actual)
    }
}
