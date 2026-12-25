package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// The small effects a feature's activation plays: healing drawn from a pool, a condition ended, a Dash, Disengage or
// Dodge, and a spell slot or a use got back; a pool's count and a touch's reach.
class FeatureLeavesReadTest {
    private val touchingAnAlly = "targeting: { creatures: 1, range: touch, side: ally }"

    private fun automatic(vararg effects: String) = "resolution: { kind: automatic, effects: [${effects.joinToString()}] }"

    private fun activations(vararg activations: String): FeatureEntry =
        aFeatureWith("activations: [${activations.joinToString { "{ $it }" }}]")

    @Test
    fun `a touch reaches a creature of the side 5 feet off`() {
        // Given
        val expected = listOf(Feature.Activation.Reach.Ally(5))

        // When
        val actual = activations("cost: [bonusAction], $touchingAnAlly, ${automatic("{ kind: heal, amount: { dice: 1d4 } }")}")
            .activations.map { it.reaches }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing drawn from a pool heals from that pool whatever its amount says`() {
        // Given
        val expected = listOf(Feature.Activation.Effect.PoolHeal(Pool.of("pool")))

        // When
        val actual = activations(
            "cost: [bonusAction], $touchingAnAlly, ${automatic("{ kind: heal, amount: { bonus: { base: 1 } }, pool: { resource: pool } }")}",
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing from a pool shared out is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution.effects.0", "heal"))

        // When
        val actual = activations(
            "cost: [bonusAction], $touchingAnAlly, ${automatic("{ kind: heal, amount: { dice: 1d4 }, divided: true, half: true, pool: { resource: pool } }")}",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pool of dice spent up to a most is told, never read as healing point for point`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activations.0.resolution.effects.0.pool.most", "most"),
            NotPlayedYet("activations.0.resolution.effects.0", "heal"),
        )

        // When
        val actual = activations(
            "cost: [bonusAction], $touchingAnAlly, ${automatic("{ kind: heal, amount: { dice: 1d6 }, pool: { resource: pool, most: { base: 1 } } }")}",
        )

        // Then
        assertEquals(expected, actual.notPlayed)
        assertEquals(emptyList(), actual.activations)
    }

    @Test
    fun `a pool of dice with no most is told too`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution.effects.0", "heal"))

        // When
        val actual = activations(
            "cost: [bonusAction], $touchingAnAlly, ${automatic("{ kind: heal, amount: { dice: 1d6 }, pool: { resource: pool } }")}",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pool spent several at once spends that count`() {
        // Given
        val expected = listOf(listOf(Feature.Activation.Spend(Pool.of("pool"), 5)))

        // When
        val actual = activations(
            "cost: [bonusAction, { resource: pool, count: 5 }], $touchingAnAlly, ${automatic("{ kind: removeCondition, condition: poisoned }")}",
        ).activations.map { it.spends }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two pools are each spent in the order written`() {
        // Given
        val expected = listOf(listOf(Feature.Activation.Spend(Pool.of("wild-shape"), 1), Feature.Activation.Spend(Pool.of("pool"), 1)))

        // When
        val actual = activations(
            "cost: [{ resource: wild-shape }, { resource: pool }], targeting: { self: true }, ${automatic("{ kind: regain, resource: 'slot:1' }")}",
        ).activations.map { it.spends }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `conditions removed end together`() {
        // Given
        val expected = listOf("end" to setOf(Condition.Charmed, Condition.Frightened))

        // When
        val actual = seen(
            activations(
                "cost: [action], targeting: { self: true }, ${automatic("{ kind: removeCondition, condition: charmed }", "{ kind: removeCondition, condition: frightened }")}",
            ),
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition removed by the user's pick is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution.effects.0.option", "option"))

        // When
        val actual = activations(
            "cost: [action], $touchingAnAlly, ${automatic("{ kind: removeCondition, condition: charmed, option: Charmed }")}",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disengage and a dash with the bonus action are the user's tactics`() {
        // Given
        val expected = listOf("tactics" to setOf(Tactic.Disengage, Tactic.Dash))

        // When
        val actual = seen(
            activations("cost: [bonusAction, { resource: pool }], targeting: { self: true }, ${automatic("{ kind: disengage }", "{ kind: dash }")}"),
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dash at half speed or a safe one is told`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activations.0.resolution.effects.0.half", "half"),
            NotPlayedYet("activations.1.resolution.effects.0.safe", "safe"),
        )

        // When
        val actual = activations(
            "cost: [bonusAction], targeting: { self: true }, ${automatic("{ kind: dash, half: true }")}",
            "cost: [bonusAction], targeting: { self: true }, ${automatic("{ kind: dash, safe: true }")}",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tactics taken with the action or given another creature are told`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.cost", "cost"), NotPlayedYet("activations.1.targeting", "targeting"))

        // When
        val actual = activations(
            "cost: [action], targeting: { self: true }, ${automatic("{ kind: dodge }")}",
            "cost: [bonusAction], $touchingAnAlly, ${automatic("{ kind: dodge }")}",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tactic beside another effect is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution", "resolution"))

        // When
        val actual = activations(
            "cost: [bonusAction], targeting: { self: true }, ${automatic("{ kind: dash }", "{ kind: heal, amount: { dice: 1d4 } }")}",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell slot of a level or a use of a pool is got back`() {
        // Given
        val expected = listOf(
            Feature.Activation.Effect.Regain(Feature.Activation.Effect.Regain.Regained.Slot(4)),
            Feature.Activation.Effect.Regain(Feature.Activation.Effect.Regain.Regained.Use(Pool.of("dragon-wings"))),
        )

        // When
        val actual = activations(
            "cost: [{ resource: pool }], targeting: { self: true }, ${automatic("{ kind: regain, resource: 'slot:4' }")}",
            "cost: [{ resource: pool, count: 3 }], targeting: { self: true }, ${automatic("{ kind: regain, resource: dragon-wings, count: 1 }")}",
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `all the slots, more than one, a slot past level 9 or one on another creature are told`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activations.0.resolution.effects.0.resource", "slots"),
            NotPlayedYet("activations.1.resolution.effects.0.count", "count"),
            NotPlayedYet("activations.2.resolution.effects.0.resource", "slot:10"),
            NotPlayedYet("activations.3.targeting", "targeting"),
        )

        // When
        val actual = activations(
            "cost: [{ resource: pool }], targeting: { self: true }, ${automatic("{ kind: regain, resource: slots }")}",
            "cost: [{ resource: pool }], targeting: { self: true }, ${automatic("{ kind: regain, resource: dragon-wings, count: all }")}",
            "cost: [{ resource: pool }], targeting: { self: true }, ${automatic("{ kind: regain, resource: 'slot:10' }")}",
            "cost: [{ resource: pool }], $touchingAnAlly, ${automatic("{ kind: regain, resource: 'slot:1' }")}",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
