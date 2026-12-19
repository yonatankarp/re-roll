package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Spells that heal: Cure Wounds (2d8 and the spellcasting modifier, 2d8 more for each higher slot level) and Healing
// Word (2d4, 2d4 more), and what a healing spell cannot be built as.

private val HEALING = Automatic.Healing(DiceExpression.of("2d8"), DiceExpression.of("2d8"))

private val Spell.healing: Automatic.Healing
    get() = when (val resolves = resolves) {
        is Automatic -> checkNotNull(resolves.healing) { "$id heals no one" }
        is Spell.Resolution.Attack, is Spell.Resolution.Save -> error("$id strikes with a roll")
    }

class SpellHealingTest {
    @Test
    fun `cure wounds cast two levels above its own heals with 6d8`() {
        // Given
        val expected = DiceExpression.of("6d8")

        // When
        val actual = CURE_WOUNDS.healing.diceAbove(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing word cast at its own level heals with 2d4`() {
        // Given
        val expected = DiceExpression.of("2d4")

        // When
        val actual = HEALING_WORD.healing.diceAbove(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a healing spell gains from a higher slot`() {
        // Given
        val expected = true

        // When
        val actual = HEALING_WORD.upcasts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing adding dice of another die for a higher slot cannot be built`() {
        // Given
        val expected = "A higher slot heals with dice of the spell's own die"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic.Healing(DiceExpression.of("2d8"), DiceExpression.of("2d4"))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts that heal cannot be built`() {
        // Given
        val dart = Damage(Amount(Amount.Rolled(DiceExpression.of("1d4"), null), null), DamageType.Force)
        val expected = "Each dart deals damage, and leaves nothing lasting"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic(Spell.Side.Foes, Spell.Targets.Darts(3), dart, emptyList(), healing = HEALING)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures given both bonuses and healing cannot be built`() {
        // Given
        val blessing = RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4"))
        val expected = "A spell that strikes creatures without darts gives them one of bonuses, healing, a ward, toughness, a cure or a mark, and deals no damage"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic(Spell.Side.Allies, Spell.Targets.Creatures(1), null, listOf(blessing), healing = HEALING)
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
