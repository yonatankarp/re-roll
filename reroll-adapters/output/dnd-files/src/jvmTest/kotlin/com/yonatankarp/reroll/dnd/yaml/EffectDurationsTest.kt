package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature's effect reads its duration as a spell and what it leaves do, by the one grammar of durations: it plays
// whole minutes of a fight and the end of this turn, tells any other piece of a duration at that piece, and refuses
// what the grammar does not know.
class EffectDurationsTest {
    private val effect = "activations.0.resolution.effects.0"

    private fun aFeatureGivingItself(effect: String) = aFeatureWith(
        "activations: [{ cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic, effects: [$effect] } }]",
    )

    private fun resistingFireFor(duration: String) = "{ kind: modifier, modifier: { kind: resistance, damage: fire }, duration: $duration }"

    private fun advantageOnTheNextAttackFor(duration: String) =
        "{ kind: modifier, modifier: { kind: advantage, on: attacks, once: true }, duration: $duration }"

    @Test
    fun `a change for whole minutes lasts that many minutes`() {
        // Given
        val expected = listOf(listOf(10, false, false, listOf(Feature.Activation.Effect.Lasting.Change.Resistance(DamageType.Fire))))

        // When
        val actual = seen(aFeatureGivingItself(resistingFireFor("{ minutes: 10 }"))).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage and standing still until this turn ends play`() {
        // Given
        val expected = listOf(Feature.Activation.Effect.SteadyAim)

        // When
        val actual = aFeatureWith(
            "activations: [{ cost: [bonusAction], unmoved: true, targeting: { self: true }, resolution: { kind: automatic, effects: [" +
                advantageOnTheNextAttackFor("{ until: turnEnd }") +
                ", { kind: modifier, modifier: { kind: actionLimit, speed: none }, duration: { until: turnEnd } }] } }]",
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each piece of a duration an effect does not play is told at that piece`() {
        // Given
        val rows = mapOf(
            "a change held with concentration is told at its concentration" to
                (resistingFireFor("{ concentration: true, minutes: 1 }") to NotPlayedYet("$effect.duration.concentration", "concentration")),
            "a change for a minute and a half is told at its minutes" to
                (resistingFireFor("{ minutes: 1.5 }") to NotPlayedYet("$effect.duration.minutes", "minutes")),
            "a change for no minutes is told at its minutes" to
                (resistingFireFor("{ minutes: 0 }") to NotPlayedYet("$effect.duration.minutes", "minutes")),
            "advantage until a later moment is told at that moment" to
                (advantageOnTheNextAttackFor("{ until: yourNextTurnEnd }") to NotPlayedYet("$effect.duration.until", "yourNextTurnEnd")),
            "advantage for as long as words say is told at its words" to
                (advantageOnTheNextAttackFor("{ text: Until dispelled }") to NotPlayedYet("$effect.duration.text", "text")),
            "instant advantage is told at its duration" to
                (advantageOnTheNextAttackFor("instantaneous") to NotPlayedYet("$effect.duration", "duration")),
            "advantage with no duration is told whole" to
                ("{ kind: modifier, modifier: { kind: advantage, on: attacks, once: true } }" to NotPlayedYet(effect, "modifier")),
        )
        val expected = rows.mapValues { (_, row) -> listOf(row.second) }

        // When
        val actual = rows.eachRead { row -> aFeatureGivingItself(row.first).notPlayed }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a change held with concentration is told at its duration before its own pieces`() {
        // Given
        val expected = listOf(
            NotPlayedYet("$effect.duration.concentration", "concentration"),
            NotPlayedYet("$effect.modifier.amount.dice", "dice"),
        )

        // When
        val actual = aFeatureGivingItself(
            "{ kind: modifier, modifier: { kind: bonus, to: spellDc, amount: { bonus: { base: 1 }, dice: 1d4 } }, " +
                "duration: { concentration: true, minutes: 1 } }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a duration the grammar does not know is refused at it`() {
        // Given
        val rows = mapOf(
            "a moment nobody knows" to "{ until: never }",
            "words that are no duration" to "soon",
            "concentration not held" to "{ concentration: false, minutes: 1 }",
        )
        val expected = rows.mapValues { true }

        // When
        val actual = rows.eachRead { duration ->
            toldOfAFeatureWith(
                "activations: [{ cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic, " +
                    "effects: [${advantageOnTheNextAttackFor(duration)}] } }]",
            ).any { it.startsWith("0.$effect.duration") }
        }

        // Then
        assertRows(expected, actual)
    }
}
