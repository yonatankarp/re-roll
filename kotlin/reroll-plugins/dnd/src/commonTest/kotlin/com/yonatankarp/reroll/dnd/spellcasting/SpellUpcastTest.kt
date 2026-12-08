package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.FakeNumbers
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A levelled spell cast with a higher slot: Guiding Bolt (level 1, 4d6 and 1d6 more a level), Acid Arrow (level 2, 4d4
// and 1d4 more), and made-up bolts of 4d6, one adding 1d8 a level and one adding nothing.

/** The dice a hit of [spell] rolls cast with a slot of [slot], as their dice in the order rolled. */
private fun diceRolled(spell: Spell, slot: Int): String {
    val dice = SeededDice(RngState.fromSeed("roll-0"))
    spell.damageWith(Spell.Level.of(slot)).amount.roll(FakeNumbers(), dice, times = 1)
    return dice.rolls.joinToString(",") { "d${it.below}" }
}

class SpellUpcastTest {
    @Test
    fun `guiding bolt adds a d6 for each slot level above its own`() {
        // Given
        val slots = listOf(1, 2, 3, 9)
        val expected = listOf("d6,d6,d6,d6", "d6,d6,d6,d6,d6", "d6,d6,d6,d6,d6,d6", List(12) { "d6" }.joinToString(","))

        // When
        val actual = slots.map { diceRolled(GUIDING_BOLT, it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid arrow, a level 2 spell, adds a d4 only above level 2`() {
        // Given
        val slots = listOf(2, 3)
        val expected = listOf("d4,d4,d4,d4", "d4,d4,d4,d4,d4")

        // When
        val actual = slots.map { diceRolled(ACID_ARROW, it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice of another die added for a higher slot add nothing`() {
        // Given
        val expected = "d6,d6,d6,d6"

        // When
        val actual = diceRolled(ODD_BOLT, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell nothing is added to for a higher slot rolls its own dice`() {
        // Given
        val expected = "d6,d6,d6,d6"

        // When
        val actual = diceRolled(FLAT_BOLT, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell is not cast with a slot below its level`() {
        // Given
        val expected = "A spell of level 2 is cast with a slot of its level or higher, not 1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { ACID_ARROW.damageWith(Spell.Level.of(1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip adds nothing for a higher slot, having none`() {
        // Given
        val expected = "A cantrip is cast without a slot, so no higher slot adds to it"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            spellAttack(
                spellId("fire-bolt"), Spell.Level.of(0), DiceExpression.of("1d10"), DamageType.Fire, null, 120,
                upcast = DiceExpression.of("1d10"),
            )
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
