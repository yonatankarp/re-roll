package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.variantId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

private fun option(weight: Int = 1) = Variant.Option(weight, effects(goto("hall")))

// Verdicts from the "variant" rows of oracle-story.ts.
class VariantTest {
    // VariantSchema: options is min(2).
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

    // VariantSchema: an option's weight is positive.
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
}
