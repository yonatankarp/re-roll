package com.yonatankarp.reroll.story.plot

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
    fun needsTwoOptions() {
        assertEquals(
            mapOf(
                0 to "A variant needs at least two options to differ by",
                1 to "A variant needs at least two options to differ by",
                2 to null,
                3 to null,
            ),
            listOf(0, 1, 2, 3).associateWith { count ->
                refusal { Variant(variantId("omen"), List(count) { option() }) }
            },
        )
    }

    // VariantSchema: an option's weight is positive.
    @Test
    fun anOptionsWeightIsPositive() {
        assertEquals(
            mapOf(
                -1 to "A variant option needs a weight of 1 or more, not -1",
                0 to "A variant option needs a weight of 1 or more, not 0",
                1 to null,
                2 to null,
            ),
            listOf(-1, 0, 1, 2).associateWith { weight -> refusal { option(weight) } },
        )
    }

    @Test
    fun keepsItsOptionsWhenTheCallersListChanges() {
        val kept = listOf(option(), option(2))
        val options = kept.toMutableList()
        val variant = Variant(variantId("omen"), options)
        options.removeLast()
        assertEquals(2, variant.options.size)
        assertSame(kept[0], variant.options[0])
        assertSame(kept[1], variant.options[1])
    }
}
