package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.CLEAR
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.RAIN
import com.yonatankarp.reroll.story.fixtures.STORM
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.theWeather
import com.yonatankarp.reroll.story.fixtures.variantId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

private fun option(weight: Int = 1) = Variant.Option(weight, effects(goto("hall")))

class VariantTest {
    // A variant has at least two options.
    @Test
    fun `needs two options`() {
        // Given
        val expected = mapOf(
            0 to "A variant needs at least two options to differ by",
            1 to "A variant needs at least two options to differ by",
            2 to null,
            3 to null,
        )

        // When
        val actual = expected.keys.associateWith { count ->
            refusal { Variant(variantId("omen"), List(count) { option() }) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // An option's weight is positive.
    @Test
    fun `an options weight is positive`() {
        // Given
        val expected = mapOf(
            -1 to "A variant option needs a weight of 1 or more, not -1",
            0 to "A variant option needs a weight of 1 or more, not 0",
            1 to null,
            2 to null,
        )

        // When
        val actual = expected.keys.associateWith { weight -> refusal { option(weight) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeps its options when the callers list changes`() {
        // Given
        val expectedFirst = option()
        val expectedSecond = option(2)
        val expectedCount = 2
        val options = mutableListOf(expectedFirst, expectedSecond)
        val variant = Variant(variantId("omen"), options)

        // When
        options.removeLast()
        val actualCount = variant.options.size
        val actualFirst = variant.options[0]
        val actualSecond = variant.options[1]

        // Then
        assertEquals(expectedCount, actualCount)
        assertSame(expectedFirst, actualFirst)
        assertSame(expectedSecond, actualSecond)
    }

    // The weather: clear weighs 1, rain 3 and a storm 2, so the die is rolled once below 6, and 0 is clear, 1 to 3
    // rain, 4 and 5 a storm.
    @Test
    fun `a roll below the sum of the weights picks the option it lands in`() {
        // Given
        val weather = theWeather()
        val expected = mapOf(0 to CLEAR, 1 to RAIN, 2 to RAIN, 3 to RAIN, 4 to STORM, 5 to STORM)
        val expectedAsked = List(6) { listOf(6) }
        val dice = expected.keys.map { LoadedDice(it) }

        // When
        val actual = expected.keys.zip(dice).associate { (face, die) -> face to weather.rolled(die).effects.all }
        val actualAsked = dice.map { it.asked }

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedAsked, actualAsked)
    }
}
