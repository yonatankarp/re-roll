package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// What a spell gives the creatures it strikes besides bonuses, healing and a ward cast so: a ward held up with
// Concentration (Shield of Faith's +2), toughness (Aid's 5) and a cure (Lesser Restoration's), each given on its own,
// and the worst of a cure's conditions a creature has.

private val RESTORATION = Automatic.Cure(setOf(Condition.Blinded, Condition.Deafened, Condition.Paralyzed, Condition.Poisoned))

private fun aSpellGiving(automatic: Automatic, concentration: Int? = null) =
    Spell(spellId("made-up"), Spell.Level.of(1), 30, automatic, concentration = concentration)

private fun toOne(
    healing: Automatic.Healing? = null,
    ward: Automatic.Ward? = null,
    toughness: Automatic.Toughness? = null,
    cure: Automatic.Cure? = null,
) = Automatic(Spell.Side.Allies, Spell.Targets.Creatures(1), null, emptyList(), healing = healing, ward = ward, toughness = toughness, cure = cure)

class SpellGiftsTest {
    @Test
    fun `a raise held up of nothing cannot be built`() {
        // Given
        val expected = "A ward raises Armor Class by 1 or more, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Automatic.Ward.HeldArmorClass(0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raise held up of 1 can be built`() {
        // Given
        val expected = 1

        // When
        val actual = Automatic.Ward.HeldArmorClass(1).bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `toughness of nothing cannot be built`() {
        // Given
        val expected = "Toughness raises Hit Points by 1 or more, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Automatic.Toughness(0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `toughness of 1 can be built`() {
        // Given
        val expected = 1

        // When
        val actual = Automatic.Toughness(1).points

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cure of no condition cannot be built`() {
        // Given
        val expected = "A cure ends at least one condition"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Automatic.Cure(emptySet()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cure keeps its own copy of the conditions it ends`() {
        // Given
        val conditions = mutableSetOf(Condition.Poisoned)
        val cure = Automatic.Cure(conditions)
        conditions += Condition.Blinded
        val expected = setOf(Condition.Poisoned)

        // When
        val actual = cure.conditions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell giving toughness and healing cannot be built`() {
        // Given
        val expected = "A spell that strikes creatures without darts gives them one of bonuses, healing, a ward, toughness, a cure or a mark, and deals no damage"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { toOne(healing = Automatic.Healing(DiceExpression.of("1d8"), DiceExpression.of("1d8")), toughness = Automatic.Toughness(5)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell giving a cure and a ward cannot be built`() {
        // Given
        val expected = "A spell that strikes creatures without darts gives them one of bonuses, healing, a ward, toughness, a cure or a mark, and deals no damage"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { toOne(ward = Automatic.Ward.HeldArmorClass(2), cure = RESTORATION) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell holding a ward up needs concentration`() {
        // Given
        val expected = "A spell is held with Concentration exactly when what it leaves on creatures lasts: bonuses, a ward held up, a mark or a condition"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aSpellGiving(toOne(ward = Automatic.Ward.HeldArmorClass(2))) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell giving toughness is held without concentration`() {
        // Given
        val expected = "A spell is held with Concentration exactly when what it leaves on creatures lasts: bonuses, a ward held up, a mark or a condition"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aSpellGiving(toOne(toughness = Automatic.Toughness(5)), concentration = 10) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell holding a ward up with concentration can be built`() {
        // Given
        val expected = 10

        // When
        val actual = aSpellGiving(toOne(ward = Automatic.Ward.HeldArmorClass(2)), concentration = 10).concentration

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of the cure's conditions paralyzed, its first, is the worst`() {
        // Given
        val has = setOf(Condition.Deafened, Condition.Poisoned, Condition.Paralyzed)
        val expected = Condition.Paralyzed

        // When
        val actual = RESTORATION.worstOf { it in has }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `blinded, in the middle, is worse than poisoned and deafened`() {
        // Given
        val has = setOf(Condition.Deafened, Condition.Poisoned, Condition.Blinded)
        val expected = Condition.Blinded

        // When
        val actual = RESTORATION.worstOf { it in has }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `deafened, its last, is ended when it is the only one`() {
        // Given
        val has = setOf(Condition.Deafened, Condition.Prone)
        val expected = Condition.Deafened

        // When
        val actual = RESTORATION.worstOf { it in has }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with none of them has nothing to cure`() {
        // Given
        val has = setOf(Condition.Prone, Condition.Stunned)
        val expected = null

        // When
        val actual = RESTORATION.worstOf { it in has }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every condition is ranked once, from worst to least`() {
        // Given
        val expected = Condition.entries.toSet() to Condition.entries.size

        // When
        val actual = Condition.worstFirst.toSet() to Condition.worstFirst.size

        // Then
        assertEquals(expected, actual)
    }
}
