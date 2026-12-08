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

// Spells that strike without a roll: Magic Missile (three darts of 1d4 + 1 Force at foes, one more for each higher
// slot level) and Bless (up to three of the caster's side add 1d4 to attack rolls and saves, one more for each), and
// what such a spell cannot be built as.

private val A_DART = Damage(Amount(Amount.Rolled(DiceExpression.of("1d4"), null), null), DamageType.Force)
private val A_BLESSING = RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4"))

private val Spell.strikes: Automatic
    get() = when (val resolves = resolves) {
        is Automatic -> resolves
        is Spell.Resolution.Attack, is Spell.Resolution.Save -> error("$id strikes with a roll")
    }

class SpellAutomaticTest {
    @Test
    fun `magic missile cast a level above its own has four darts`() {
        // Given
        val expected = Spell.Targets.Darts(4)

        // When
        val actual = MAGIC_MISSILE.strikes.targetsAbove(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless cast a level above its own strikes up to four creatures`() {
        // Given
        val expected = Spell.Targets.Creatures(4)

        // When
        val actual = BLESS.strikes.targetsAbove(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with its own level's slot magic missile has its three darts`() {
        // Given
        val expected = Spell.Targets.Darts(3)

        // When
        val actual = MAGIC_MISSILE.strikes.targetsAbove(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell that adds targets for a higher slot upcasts`() {
        // Given
        val expected = listOf(true, true)

        // When
        val actual = listOf(MAGIC_MISSILE.upcasts, BLESS.upcasts)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts that add none for a higher slot do not upcast`() {
        // Given
        val strikes = Automatic(Spell.Side.Foes, Spell.Targets.Darts(3), A_DART, emptyList())
        val darts = Spell(testSpellId("flat-darts"), Spell.Level.of(1), 120, strikes)
        val expected = false

        // When
        val actual = darts.upcasts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts that deal no damage cannot be built`() {
        // Given
        val expected = "Each dart deals damage, and leaves nothing lasting"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic(Spell.Side.Foes, Spell.Targets.Darts(3), null, listOf(A_BLESSING))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts that leave a bonus cannot be built`() {
        // Given
        val expected = "Each dart deals damage, and leaves nothing lasting"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic(Spell.Side.Foes, Spell.Targets.Darts(3), A_DART, listOf(A_BLESSING))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures struck with neither a bonus, healing nor a ward to give cannot be built`() {
        // Given
        val expected = "A spell that strikes creatures without darts gives them one of bonuses, healing, a ward, toughness, a cure or a mark, and deals no damage"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic(Spell.Side.Allies, Spell.Targets.Creatures(3), null, emptyList())
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures struck with damage cannot be built`() {
        // Given
        val expected = "A spell that strikes creatures without darts gives them one of bonuses, healing, a ward, toughness, a cure or a mark, and deals no damage"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic(Spell.Side.Allies, Spell.Targets.Creatures(3), A_DART, listOf(A_BLESSING))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fewer targets for a higher slot cannot be built`() {
        // Given
        val expected = "A higher slot adds no fewer targets, not -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Automatic(Spell.Side.Foes, Spell.Targets.Darts(3), A_DART, emptyList(), moreTargets = -1)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no darts at all cannot be built`() {
        // Given
        val expected = "A spell makes at least one dart, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Spell.Targets.Darts(0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no creatures at all cannot be built`() {
        // Given
        val expected = "A spell strikes at least one creature, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Spell.Targets.Creatures(0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip adding targets for a higher slot cannot be built`() {
        // Given
        val expected = "A cantrip is cast without a slot, so no higher slot adds to it"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Spell(
                testSpellId("cantrip-darts"), Spell.Level.of(0), 120,
                Automatic(Spell.Side.Foes, Spell.Targets.Darts(1), A_DART, emptyList(), moreTargets = 1),
            )
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell that strikes without a roll deals no spell attack damage`() {
        // Given
        val expected = "srd52:spell/magic-missile makes no spell attack"

        // When
        val actual = assertFailsWith<IllegalStateException> { MAGIC_MISSILE.damageWith(Spell.Level.of(1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slot below the spell's own level is refused`() {
        // Given
        val expected = "A spell of level 2 is cast with a slot of its level or higher, not 1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { ACID_ARROW.levelsAbove(Spell.Level.of(1)) }.message

        // Then
        assertEquals(expected, actual)
    }
}
