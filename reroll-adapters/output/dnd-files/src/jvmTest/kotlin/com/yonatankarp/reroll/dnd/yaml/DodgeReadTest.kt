package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature taken with the Reaction alone when an attack roll hits its user (`hitByAttack: true`), on itself, halving
// the damage (`reduceDamage` with `halve: true`), plays as Uncanny Dodge; any other cost, reach or resolution is told.

private const val WHEN_HIT = "trigger: { hitByAttack: true }"

private const val ITSELF = "targeting: { self: true }"

private const val HALVED = "resolution: { kind: automatic, effects: [{ kind: reduceDamage, halve: true }] }"

private fun aDodge(keys: String): FeatureEntry = aFeatureWith("activations: [{ $keys }]")

private fun FeatureEntry.read() = passives.map(::seen) to notPlayed

private fun told(key: String) = emptyList<Any>() to listOf(NotPlayedYet("activations.0.$key", key))

class DodgeReadTest {
    @Test
    fun `the shipped uncanny dodge plays as halving a hit on its user`() {
        // Given
        val expected = listOf(seen(Passive.HalvesAHit)) to emptyList<NotPlayedYet>()

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/uncanny-dodge").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped deflect attacks, taken only against some types of damage, plays no dodge`() {
        // Given
        val expected = false

        // When
        val actual = Passive.HalvesAHit in shipped<FeatureEntry>("srd52:feature/deflect-attacks").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge taken only against slashing damage plays no dodge`() {
        // Given
        val expected = false

        // When
        val actual = Passive.HalvesAHit in aDodge("cost: [reaction], trigger: { hitByAttack: true, damagedBy: [slashing] }, $ITSELF, $HALVED").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge costing a use of a pool too is told at its cost`() {
        // Given
        val expected = told("cost")

        // When
        val actual = aDodge("cost: [reaction, { resource: ki }], $WHEN_HIT, $ITSELF, $HALVED").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge for an ally is told at its targeting`() {
        // Given
        val expected = told("targeting")

        // When
        val actual = aDodge("cost: [reaction], $WHEN_HIT, targeting: { creatures: 1, range: 5, side: ally }, $HALVED").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge lessening the damage by dice is told at its resolution`() {
        // Given
        val expected = told("resolution")

        // When
        val actual = aDodge("cost: [reaction], $WHEN_HIT, $ITSELF, resolution: { kind: automatic, effects: [{ kind: reduceDamage, amount: { dice: 1d10 } }] }")
            .read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge with a label is told at its label`() {
        // Given
        val expected = told("label")

        // When
        val actual = aDodge("cost: [reaction], label: Dodge, $WHEN_HIT, $ITSELF, $HALVED").read()

        // Then
        assertEquals(expected, actual)
    }
}
