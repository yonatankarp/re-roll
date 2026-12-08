package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// What is wrong with a feature is told to the author at its place, and nothing a content knows of is refused.
class FeatureFlawsTest {
    @Test
    fun `a key no feature knows of is refused`() {
        // Given
        val expected = listOf("0: Unrecognized key: \"glow\"")

        // When
        val actual = toldOfAFeatureWith("glow: true")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a passive of a kind nobody knows of is refused`() {
        // Given
        val expected = 1

        // When
        val actual = toldOfAFeatureWith("passives: [{ kind: glowing }]").count { it.startsWith("0.passives.0.kind: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key a played passive does not know of is refused`() {
        // Given
        val expected = listOf("0.passives.0: Unrecognized key: \"glow\"")

        // When
        val actual = toldOfAFeatureWith("passives: [{ kind: seesInDarkness, feet: 60, glow: true }]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pool with no name is refused`() {
        // Given
        val expected = 1

        // When
        val actual = toldOfAFeatureWith("passives: [{ kind: checkRescue, bonusDice: 1d4, resource: ' ', keep: true }]")
            .count { it.startsWith("0.passives.0.resource: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells given from a level that is not one are refused at that key`() {
        // Given
        val expected = 1

        // When
        val actual = toldOfAFeatureWith("spells: { '21': ['srd52:spell/bless'] }").count { it.startsWith("0.spells.21: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a self reach that is false is refused`() {
        // Given
        val expected = 1

        // When
        val actual = toldOfAFeatureWith(
            "activations: [{ cost: [action], targeting: { self: false }, resolution: { kind: automatic, effects: [{ kind: extraAction }] } }]",
        ).count { it.startsWith("0.activations.0.targeting.self: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a broken key under a piece not played is still refused`() {
        // Given
        val expected = 1

        // When
        val actual = toldOfAFeatureWith("passives: [{ kind: modifier, modifier: { kind: bonus, to: saves, amount: { bonus: { base: x } } } }]")
            .count { it.startsWith("0.passives.0.modifier.amount.bonus.base: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical range from a 20 is refused`() {
        // Given
        val expected = 1

        // When
        val actual = toldOfAFeatureWith("passives: [{ kind: criticalRange, from: 20 }]").count { it.startsWith("0.passives.0.from: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darkvision under 5 feet is refused`() {
        // Given
        val expected = 1

        // When
        val actual = toldOfAFeatureWith("passives: [{ kind: seesInDarkness, feet: 4 }]").count { it.startsWith("0.passives.0.feet: ") }

        // Then
        assertEquals(expected, actual)
    }
}
