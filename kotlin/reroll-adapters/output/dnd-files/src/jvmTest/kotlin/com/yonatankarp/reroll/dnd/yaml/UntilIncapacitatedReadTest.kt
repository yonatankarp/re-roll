package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A change written to end early when its user is Incapacitated plays only as a Rage's, which ends so; anywhere else it
// is told and the activation left out. A Monk's Martial Arts and Unarmored Movement, which hold only without armour or
// a Shield, play nothing yet, so neither plays without that limit.
class UntilIncapacitatedReadTest {
    private val resistingFire =
        "{ kind: modifier, modifier: { kind: resistance, damage: fire }, duration: { minutes: 10 }, untilIncapacitated: true }"

    private fun selfFor(cost: String, effect: String): FeatureEntry = aFeatureWith(
        "activations: [{ cost: $cost, targeting: { self: true }, resolution: { kind: automatic, effects: [$effect] } }]",
    )

    @Test
    fun `a rage's change that ends when its user is incapacitated plays extended turn by turn`() {
        // Given
        val expected = listOf(listOf(10, false, true, listOf(Feature.Activation.Effect.Lasting.Change.Resistance(DamageType.Fire)))) to
            emptyList<NotPlayedYet>()

        // When
        val read = selfFor("[bonusAction, { resource: rage }]", resistingFire)
        val actual = seen(read).activations.map { it.effect } to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another pool's change that ends when its user is incapacitated is told and left out`() {
        // Given
        val expected = emptyList<ActivationSeen>() to
            listOf(NotPlayedYet("activations.0.resolution.effects.0.untilIncapacitated", "untilIncapacitated"))

        // When
        val read = selfFor("[bonusAction, { resource: sorcery }]", resistingFire)
        val actual = seen(read).activations to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on the next attack that ends when its user is incapacitated is told even in a rage`() {
        // Given
        val expected = emptyList<ActivationSeen>() to
            listOf(NotPlayedYet("activations.0.resolution.effects.0.untilIncapacitated", "untilIncapacitated"))

        // When
        val read = selfFor(
            "[{ resource: rage }]",
            "{ kind: modifier, modifier: { kind: advantage, on: attacks, once: true }, duration: { until: turnEnd }, untilIncapacitated: true }",
        )
        val actual = seen(read).activations to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped martial arts and unarmored movement play nothing`() {
        // Given
        val expected = listOf(emptyList<Any>() to emptyList<ActivationSeen>(), emptyList<Any>() to emptyList())

        // When
        val actual = listOf("srd52:feature/martial-arts", "srd52:feature/unarmored-movement")
            .map { seen(shipped<FeatureEntry>(it)) }.map { it.passives to it.activations }

        // Then
        assertEquals(expected, actual)
    }
}
