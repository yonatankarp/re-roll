package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.character.longsword
import com.yonatankarp.reroll.dnd.character.theFighterWithRogueLevels
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.system.PARTY_RULEBOOK
import com.yonatankarp.reroll.dnd.system.aGoblin
import com.yonatankarp.reroll.dnd.system.numbers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

// Dice that grow with a creature's levels: 1d10 and 1d10 more at character levels 5, 11 and 17, as a dragonborn's breath
// (srd52:feature/dragonborn-black-dragon-ancestry), and 2d6 and 1d6 more at class levels 10 and 14, as Land's Aid's
// (srd52:feature/land-s-aid), the class being the Rogue here.

private fun levels(vararg levels: Int) = levels.map(Level::of)

private val BY_TIER = Amount.Growth(DiceExpression.of("1d10"), levels(5, 11, 17), characterClass = null)

private val BY_ROGUE_LEVEL = Amount.Growth(DiceExpression.of("1d6"), levels(10, 14), SrdFormulas.rogue)

private fun anAmountOf(dice: String, scaled: String? = null, bonus: Formula? = null) =
    Amount(Amount.Rolled(DiceExpression.of(dice), scaled?.let(ScalingKey::of)), bonus)

private fun Amount?.diceOf(numbers: Numbers): String? = this?.diceFor(numbers)?.let { "${it.count}d${it.die.sides}" }

private fun aCharacterOfLevel(level: Int) = FakeNumbers(level = level)

private fun aRogueOfLevel(level: Int) = FakeNumbers(classLevels = mapOf(SrdFormulas.rogue to level), level = level)

class AmountGrowthTest {
    @Test
    fun `dice grown by tier are added at character levels 5, 11 and 17`() {
        // Given
        val breath = anAmountOf("1d10").growing(BY_TIER)
        val expected = mapOf(4 to "1d10", 5 to "2d10", 10 to "2d10", 11 to "3d10", 16 to "3d10", 17 to "4d10")

        // When
        val actual = expected.keys.associateWith { breath.diceOf(aCharacterOfLevel(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice grown by a class are added at that class's levels`() {
        // Given
        val aid = anAmountOf("2d6").growing(BY_ROGUE_LEVEL)
        val expected = mapOf(9 to "2d6", 10 to "3d6", 13 to "3d6", 14 to "4d6")

        // When
        val actual = expected.keys.associateWith { aid.diceOf(aRogueOfLevel(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another class's levels add no dice grown by a class`() {
        // Given
        val aid = anAmountOf("2d6").growing(BY_ROGUE_LEVEL)
        val aLevelTwentyFighter = FakeNumbers(classLevels = mapOf(SrdFormulas.fighter to 20), level = 20)
        val expected = "2d6"

        // When
        val actual = aid.diceOf(aLevelTwentyFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with four rogue levels is level 5 and rolls the dice of its tier`() {
        // Given
        val breath = anAmountOf("1d10").growing(BY_TIER)
        val expected = listOf("1d10", "2d10")

        // When
        val actual = listOf(3, 4).map { breath.diceOf(theFighterWithRogueLevels(it, listOf(longsword))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the grown dice are rolled and the bonus is added once`() {
        // Given
        val healing = requireNotNull(anAmountOf("1d10", bonus = Formula(3, emptyList(), null)).growing(BY_TIER))
        val expected = WithFaces(total = 16, facesLeft = listOf(9))

        // When
        val actual = healing.withFaces(6, 7, 9, numbers = aCharacterOfLevel(5), times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the average, and twice it, count the grown dice`() {
        // Given
        val breath = requireNotNull(anAmountOf("1d10").growing(BY_TIER))
        val expected = 16.5 to 33

        // When
        val actual = aCharacterOfLevel(11).let { breath.averageAt(it, times = 1) to breath.doubledAverage(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice counted by a scaling number grow beside it`() {
        // Given
        val spark = anAmountOf("1d10", scaled = "divineSpark").growing(BY_TIER)
        val numbers = FakeNumbers(scaling = mapOf(ScalingKey.of("divineSpark") to 2), level = 5)
        val expected = "3d10"

        // When
        val actual = spark.diceOf(numbers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice grow by their tier and by a class together`() {
        // Given
        val both = anAmountOf("1d6").growing(BY_ROGUE_LEVEL)
            ?.growing(Amount.Growth(DiceExpression.of("2d6"), levels(5), characterClass = null))
        val expected = "4d6"

        // When
        val actual = both.diceOf(aRogueOfLevel(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amount of another die does not grow`() {
        // Given
        val healing = anAmountOf("2d8")

        // When
        val actual = healing.growing(BY_TIER)

        // Then
        assertNull(actual)
    }

    @Test
    fun `an amount that rolls no dice does not grow`() {
        // Given
        val flat = Amount(null, Formula(5, emptyList(), null))

        // When
        val actual = flat.growing(BY_TIER)

        // Then
        assertNull(actual)
    }

    @Test
    fun `dice cannot be made to grow by another die`() {
        // Given
        val expected = "An amount grows by dice of its own die"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Amount.Rolled(DiceExpression.of("2d8"), null, listOf(BY_TIER)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grown amount never comes to less than its least`() {
        // Given
        val healing = Amount(Amount.Rolled(DiceExpression.of("1d10"), null), Formula(-9, emptyList(), null), least = 4)
        val expected = 4

        // When
        val actual = healing.growing(BY_TIER)?.withFaces(1, 2, numbers = aCharacterOfLevel(5), times = 1)?.total

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block has no level and grows no dice`() {
        // Given
        val breath = anAmountOf("1d10").growing(BY_TIER)
        val expected = "1d10"

        // When
        val actual = breath.diceOf(aGoblin().numbers(PARTY_RULEBOOK))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice cannot be made to grow twice at a level`() {
        // Given
        val expected = "An amount grows once at a level"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Amount.Growth(DiceExpression.of("1d6"), levels(10, 10), SrdFormulas.rogue) }.message

        // Then
        assertEquals(expected, actual)
    }
}
