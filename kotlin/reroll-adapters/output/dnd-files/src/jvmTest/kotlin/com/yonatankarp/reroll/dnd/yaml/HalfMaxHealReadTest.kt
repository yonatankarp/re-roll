package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature's healing to half the target's own Hit Point maximum is told, and its amount, which it does not use and may
// leave empty, is left unchecked: the activation is left out, and nothing refused.
class HalfMaxHealReadTest {
    private fun healingHalf(amount: String): FeatureEntry = aFeatureWith(
        "activations: [{ cost: [action], targeting: { self: true }, resolution: { kind: automatic, " +
            "effects: [{ kind: heal, amount: $amount, halfMax: true }] } }]",
    )

    @Test
    fun `healing to half the maximum with an empty amount is told at its half`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution.effects.0.halfMax", "halfMax"))

        // When
        val actual = healingHalf("{}").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing to half the maximum with an amount written is told at its half and its amount`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activations.0.resolution.effects.0.halfMax", "halfMax"),
            NotPlayedYet("activations.0.resolution.effects.0.amount", "amount"),
        )

        // When
        val actual = healingHalf("{ dice: 1d4 }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing to half the maximum is left out`() {
        // Given
        val expected = 0

        // When
        val actual = healingHalf("{}").activations.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing with an empty amount and no half is still refused`() {
        // Given
        val expected = listOf("0.activations.0.resolution.effects.0.amount: not written in any way allowed here")

        // When
        val actual = toldOfAFeatureWith(
            "activations: [{ cost: [action], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: heal, amount: {} }] } }]",
        )

        // Then
        assertEquals(expected, actual)
    }
}
