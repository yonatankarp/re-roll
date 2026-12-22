package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature that works on another creature than its user (`notSelf`), as Bardic Inspiration, and one whose action is the
// Magic action (`magic` in its cost), as Divine Spark, which the action Action Surge gives can't be.
class FeatureAnotherAndMagicTest {
    private val healing = "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] }"

    private fun activations(vararg activations: String): FeatureEntry =
        aFeatureWith("activations: [${activations.joinToString { "{ $it }" }}]")

    @Test
    fun `one creature of the user's side other than the user is reached within its range`() {
        // Given
        val expected = listOf(Feature.Activation.Reach.Ally(60, notSelf = true))

        // When
        val actual = activations("cost: [action], targeting: { creatures: 1, range: 60, side: ally, notSelf: true }, $healing")
            .activations.map { it.reaches }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one creature of the user's side written without notSelf may be the user`() {
        // Given
        val expected = listOf(Feature.Activation.Reach.Ally(60, notSelf = false), Feature.Activation.Reach.Ally(60, notSelf = false))

        // When
        val actual = activations(
            "cost: [action], targeting: { creatures: 1, range: 60, side: ally }, $healing",
            "cost: [action], targeting: { creatures: 1, range: 60, side: ally, notSelf: false }, $healing",
        ).activations.map { it.reaches }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `notSelf on bloodied allies or on a foe is told and left out`() {
        // Given
        val expected = 0 to listOf(
            NotPlayedYet("activations.0.targeting.notSelf", "notSelf"),
            NotPlayedYet("activations.1.targeting.notSelf", "notSelf"),
        )

        // When
        val read = activations(
            "cost: [action], targeting: { creatures: 5, range: 30, side: ally, bloodied: true, notSelf: true }, " +
                "resolution: { kind: automatic, effects: [{ kind: heal, amount: { bonus: { base: 5 } }, divided: true, half: true }] }",
            "cost: [action], targeting: { creatures: 1, range: 30, side: enemy, notSelf: true }, $healing",
        )
        val actual = read.activations.size to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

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
