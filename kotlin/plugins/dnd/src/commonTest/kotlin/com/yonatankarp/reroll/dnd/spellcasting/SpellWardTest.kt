package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic.Ward
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A spell's ward: a base Armor Class of 10 or more (Mage Armor's 13), or a raise of 1 or more (Shield's 5), given to
// creatures struck without darts, and on its own.

private val A_DART = Damage(Amount(Amount.Rolled(DiceExpression.of("1d4"), null), null), DamageType.Force)

private val MAGE_ARMOR_WARD = Ward.BaseArmorClass(13)

class SpellWardTest {
    @Test
    fun `a base armor class below the 10 of no armour cannot be built`() {
        // Given
        val expected = "A base Armor Class is at least the 10 of no armour, not 9"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Ward.BaseArmorClass(9) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base armor class of 10 can be built`() {
        // Given
        val expected = 10

        // When
        val actual = Ward.BaseArmorClass(10).base

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raise of nothing cannot be built`() {
        // Given
        val expected = "A ward raises Armor Class by 1 or more, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Ward.RaisedArmorClass(0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raise of 1 can be built`() {
        // Given
        val expected = 1

        // When
        val actual = Ward.RaisedArmorClass(1).bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts that leave a ward cannot be built`() {
        // Given
        val expected = "Each dart deals damage, and leaves nothing lasting"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic(Spell.Side.Foes, Spell.Targets.Darts(3), A_DART, emptyList(), ward = MAGE_ARMOR_WARD)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures given both bonuses and a ward cannot be built`() {
        // Given
        val expected = "A spell that strikes creatures without darts gives them one of bonuses, healing, a ward, toughness, a cure or a mark, and deals no damage"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic(
                Spell.Side.Allies, Spell.Targets.Creatures(1), null,
                listOf(RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4"))), ward = MAGE_ARMOR_WARD,
            )
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures both healed and warded cannot be built`() {
        // Given
        val expected = "A spell that strikes creatures without darts gives them one of bonuses, healing, a ward, toughness, a cure or a mark, and deals no damage"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic(
                Spell.Side.Allies, Spell.Targets.Creatures(1), null, emptyList(),
                healing = Automatic.Healing(DiceExpression.of("2d8"), DiceExpression.of("2d8")), ward = MAGE_ARMOR_WARD,
            )
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
