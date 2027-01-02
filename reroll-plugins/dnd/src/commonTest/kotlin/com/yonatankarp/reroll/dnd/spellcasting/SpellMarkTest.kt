package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A spell marking a foe, as Hunter's Mark: its mark is the one thing it gives, held with Concentration.

private val A_MARK = Automatic.Mark(DiceExpression.of("1d6"), DamageType.Force)

private fun marking() = Automatic.Gives(Spell.Side.Foes, Spell.Targets.Creatures(1), A_MARK)

class SpellMarkTest {
    @Test
    fun `a spell marking a foe needs concentration`() {
        // Given
        val expected = "A spell is held with Concentration exactly when what it leaves on creatures lasts: bonuses, a ward held up, a mark or a condition"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Spell(spellId("made-up"), Spell.Level.of(1), 90, marking()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark and a favor grow by dice of their own die alone`() {
        // Given
        val d6 = DiceExpression.of("1d6")
        val d8 = DiceExpression.of("1d8")
        val expected = List(2) { "A higher slot adds dice of the spell's own die, not $d8 to $d6" }

        // When
        val actual = listOf(
            assertFailsWith<IllegalArgumentException> { Automatic.Mark(d6, DamageType.Force, upcast = d8) }.message,
            assertFailsWith<IllegalArgumentException> { Automatic.Favor(d6, DamageType.Radiant, 1, upcast = d8) }.message,
        )

        // Then
        assertEquals(expected, actual)
    }
}
