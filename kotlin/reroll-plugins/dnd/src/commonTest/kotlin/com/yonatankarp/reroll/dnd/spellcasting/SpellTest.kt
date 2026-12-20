package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.FakeNumbers
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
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
            spellAttack(
                spellId("guiding-bolt"), Spell.Level.of(1), DiceExpression.of("4d6"), DamageType.Radiant,
                DiceExpression.of("1d6"), 120,
            )
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip adds its upgrade once for each time it has grown`() {
        // Given: Fire Bolt's 1d10 adding 1d10, made-up cantrips of 2d8 adding 1d8 and of 1d6 adding 2d6, at each tier,
        // as the dice a hit rolls
        val tiers = listOf(
            CantripTier.BelowFive, CantripTier.FromFive, CantripTier.FromEleven, CantripTier.FromSeventeen,
        )
        val table = listOf(
            FIRE_BOLT to listOf("d10", "d10,d10", "d10,d10,d10", "d10,d10,d10,d10"),
            aMadeUpCantrip("two-eights", "2d8", "1d8") to listOf("d8,d8", "d8,d8,d8", "d8,d8,d8,d8", "d8,d8,d8,d8,d8"),
            aMadeUpCantrip("one-six", "1d6", "2d6") to
                listOf("d6", "d6,d6,d6", "d6,d6,d6,d6,d6", "d6,d6,d6,d6,d6,d6,d6"),
        )
        val expected = table.map { (_, dice) -> dice }

        // When
        val actual = table.map { (spell, _) ->
            tiers.map { tier ->
                val dice = SeededDice(RngState.fromSeed("roll-0"))
                spell.attack.damageAt(tier).amount.roll(FakeNumbers(), dice, times = 1)
                dice.rolls.joinToString(",") { "d${it.below}" }
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell reaching under 5 feet cannot be built`() {
        // Given
        val expected = "A spell reaches at least 5 feet, not 4"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            spellAttack(spellId("fire-bolt"), Spell.Level.of(0), DiceExpression.of("1d10"), DamageType.Fire, null, 4)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack by touch reaches 5 feet`() {
        // Given
        val expected = 5

        // When
        val actual =
            spellAttack(spellId("shocking-grasp"), Spell.Level.of(0), DiceExpression.of("1d8"), DamageType.Lightning, null, 5)
                .range

        // Then
        assertEquals(expected, actual)
    }
}
