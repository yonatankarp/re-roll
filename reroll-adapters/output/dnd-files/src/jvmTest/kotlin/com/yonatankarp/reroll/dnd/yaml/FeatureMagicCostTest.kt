package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature whose action is the Magic action (`magic` in its cost), as Divine Spark, which the action Action Surge gives
// can't be.
class FeatureMagicCostTest {
    private val healing = "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] }"

    private fun activations(vararg activations: String): FeatureEntry =
        aFeatureWith("activations: [${activations.joinToString { "{ $it }" }}]")

    @Test
    fun `the magic action costs the action and is marked as the magic action`() {
        // Given
        val expected = listOf(Feature.Activation.Cost.Action to true, Feature.Activation.Cost.Action to false)

        // When
        val actual = activations(
            "cost: [magic], targeting: { self: true }, $healing",
            "cost: [action], targeting: { self: true }, $healing",
        ).activations.map { it.cost to it.magic }

        // Then
        assertEquals(expected, actual)
    }
}
