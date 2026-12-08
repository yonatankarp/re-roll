package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature's one resource is the uses it counts, given back as rests end; any other way of counting them is told.
class FeatureUsesTest {
    private fun resources(vararg resources: String): FeatureEntry = aFeatureWith("resources: [${resources.joinToString()}]")

    @Test
    fun `a resource counts its uses in its pool and gives back one or all as each rest ends`() {
        // Given
        val expected = Triple(Pool.of("ki"), 7, mapOf(Rest.Short to Feature.Uses.Recharge.One, Rest.Long to Feature.Uses.Recharge.All))

        // When
        val uses = resources(
            "{ id: ki, max: { add: [{ kind: classLevel, class: 'srd52:class/monk' }] }, recharge: [{ on: shortRest, amount: 1 }, { on: longRest, amount: all }] }",
        ).uses
        val actual = uses?.let { Triple(it.pool, it.most(ACreature), it.recharges) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no resource counts no uses`() {
        // Given
        val expected: Feature.Uses? = null

        // When
        val actual = resources().uses

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `uses that come back two at a time are told and not counted`() {
        // Given
        val expected = null to listOf(NotPlayedYet("resources.0.recharge.0.amount", "amount"))

        // When
        val read = resources("{ id: a, max: { base: 3 }, recharge: [{ on: longRest, amount: 2 }] }")
        val actual = read.uses to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `uses that come back at dawn are told and not counted`() {
        // Given
        val expected = null to listOf(NotPlayedYet("resources.0.recharge.0.on", "dawn"))

        // When
        val read = resources("{ id: a, max: { base: 3 }, recharge: [{ on: dawn, amount: all }] }")
        val actual = read.uses to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `uses that come back by a number worked out are told`() {
        // Given
        val expected = listOf(NotPlayedYet("resources.0.recharge.0.amount", "amount"))

        // When
        val actual = resources("{ id: a, max: { base: 3 }, recharge: [{ on: longRest, amount: { add: [{ kind: proficiency }] } }] }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature with two resources is told and counts none`() {
        // Given
        val expected = null to listOf(NotPlayedYet("resources", "resources"))

        // When
        val read = resources(
            "{ id: a, max: { base: 1 }, recharge: [{ on: longRest, amount: all }] }",
            "{ id: b, max: { base: 1 }, recharge: [{ on: longRest, amount: all }] }",
        )
        val actual = read.uses to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two recharges on the same rest are told`() {
        // Given
        val expected = null to listOf(NotPlayedYet("resources.0.recharge", "recharge"))

        // When
        val read = resources("{ id: a, max: { base: 1 }, recharge: [{ on: longRest, amount: 1 }, { on: longRest, amount: all }] }")
        val actual = read.uses to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
