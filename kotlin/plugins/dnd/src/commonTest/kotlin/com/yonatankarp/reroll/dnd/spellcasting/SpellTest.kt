package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SpellTest {
    @Test
    fun `a spells level is zero to nine`() {
        // Given: the first and last levels, then those just past them and the extremes
        val table = listOf(0, 9, -1, 10, Int.MIN_VALUE, Int.MAX_VALUE)
        val expected = listOf(true, true, false, false, false, false)

        // When
        val actual = table.map { Spell.Level.parse(it) != null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell level that cannot be read cannot be asked for outright`() {
        // Given
        val expected = "A spell's level is 0 to 9, not 10"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Spell.Level.of(10) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only a cantrip grows with its casters level`() {
        // Given: Guiding Bolt, a level 1 spell, given a cantrip's upgrade
        val expected = "Only a cantrip grows with its caster's level"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Spell(
                spellId("guiding-bolt"), Spell.Level.of(1), DiceExpression.of("4d6"), DamageType.Radiant,
                DiceExpression.of("1d6"),
            )
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
