package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature's spells cast without a slot by spending one of its own uses, as Favored Enemy's Hunter's Mark. Cast so
// once a rest, only some ways, or with another feature's uses, it is told and its spells are cast with slots.

private const val OWN_USES = "resources: [{ id: own, max: { base: 2 }, recharge: [{ on: longRest, amount: all }] }]"

class FreeCastReadTest {
    @Test
    fun `favored enemy casts its spells with its own uses`() {
        // Given
        val expected = Pool.of("favored-enemy")

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/favored-enemy").freeCasts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells cast with the feature's own uses play`() {
        // Given
        val expected = Pool.of("own") to emptyList<NotPlayedYet>()

        // When
        val actual = aFeatureWith("$OWN_USES, freeCast: { resource: own }").let { it.freeCasts to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells cast once a rest each are told`() {
        // Given
        val expected = null to listOf(NotPlayedYet("freeCast", "freeCast"))

        // When
        val actual = aFeatureWith("$OWN_USES, freeCast: true").let { it.freeCasts to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells cast only on the caster are told`() {
        // Given
        val expected = null to listOf(NotPlayedYet("freeCast", "freeCast"))

        // When
        val actual = aFeatureWith("$OWN_USES, freeCast: { self: true }").let { it.freeCasts to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells cast with a use and only some way are told at that way`() {
        // Given
        val expected = null to listOf(NotPlayedYet("freeCast.bonusAction", "bonusAction"))

        // When
        val actual = aFeatureWith("$OWN_USES, freeCast: { resource: own, bonusAction: true }").let { it.freeCasts to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells cast with another feature's uses are told`() {
        // Given
        val expected = null to listOf(NotPlayedYet("freeCast", "resource"))

        // When
        val actual = aFeatureWith("$OWN_USES, freeCast: { resource: channel-divinity }").let { it.freeCasts to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }
}
