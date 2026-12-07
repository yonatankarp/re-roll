package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An activation plays where its cost, reach and effects make one the rules know, and is told and left out otherwise.
class FeatureActivationsTest {
    private val advantageThisTurn = "{ kind: modifier, modifier: { kind: advantage, on: attacks, once: true }, duration: { until: turnEnd } }"

    private val standingStill = "{ kind: modifier, modifier: { kind: actionLimit, speed: none }, duration: { until: turnEnd } }"

    private val healing = "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] }"

    private val healSelf = "targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] }"

    private fun activations(vararg activations: String): FeatureEntry =
        aFeatureWith("activations: [${activations.joinToString { "{ $it }" }}]")

    @Test
    fun `an action that heals the one using it costs the action and spends nothing`() {
        // Given
        val expected = listOf(ActivationSeen(Feature.Activation.Cost.Action, null, null, Feature.Activation.Reach.Itself, "heal" to 5))

        // When
        val actual = seen(activations("cost: [action], $healSelf")).activations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a use of a pool with no part of the turn costs nothing else`() {
        // Given
        val expected = listOf(Feature.Activation.Cost.Free to Pool.of("surge"))

        // When
        val actual = activations("cost: [{ resource: surge }], $healSelf").activations.map { it.cost to it.spends }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cost of two parts of the turn or of two pools is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.cost", "cost"), NotPlayedYet("activations.1.cost", "cost"))

        // When
        val actual = activations(
            "cost: [action, bonusAction], $healSelf",
            "cost: [{ resource: a }, { resource: b }], $healSelf",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction is told by its cost and left out`() {
        // Given
        val expected = 0 to listOf(NotPlayedYet("activations.0.cost.0", "reaction"))

        // When
        val read = activations("cost: [reaction], $healSelf")
        val actual = read.activations.size to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one creature of the user's side or one foe is reached within its range`() {
        // Given
        val expected = listOf(Feature.Activation.Reach.Ally(30), Feature.Activation.Reach.Foe(60))

        // When
        val actual = activations(
            "cost: [action], targeting: { creatures: 1, range: 30, side: ally }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] }",
            "cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] }",
        ).activations.map { it.reaches }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bloodied allies up to a count share out healing`() {
        // Given
        val expected = listOf(ActivationSeen(Feature.Activation.Cost.Action, null, null, Feature.Activation.Reach.BloodiedAllies(30, 5), "shared heal" to 10))

        // When
        val actual = seen(
            activations(
                "cost: [action], targeting: { creatures: 5, range: 30, side: ally, bloodied: true }, " +
                    "resolution: { kind: automatic, effects: [{ kind: heal, amount: { bonus: { base: 5 } }, divided: true, half: true }] }",
            ),
        ).activations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two foes an area or a touch are told by how they are reached`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activations.0.targeting", "creatures"),
            NotPlayedYet("activations.1.targeting", "area"),
            NotPlayedYet("activations.2.targeting.range", "range"),
        )

        // When
        val actual = activations(
            "cost: [action], targeting: { creatures: 2, range: 30, side: enemy }, $healing",
            "cost: [action], targeting: { area: { shape: cone, radius: 15 }, range: self, side: enemy }, $healing",
            "cost: [action], targeting: { creatures: 1, range: touch, side: ally }, $healing",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save against the spell save dc deals its damage halved on a success`() {
        // Given
        val expected = listOf<Any>(listOf(Ability.Dexterity, 14, DamageType.Fire))

        // When
        val actual = seen(
            activations(
                "cost: [action], label: Burn, targeting: { creatures: 1, range: 30, side: enemy }, resolution: { kind: save, ability: dex, " +
                    "dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d6 }, type: fire }], onSuccessDamage: half }",
            ),
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save against another dc or with no damage on a success is told`() {
        // Given
        val foe = "cost: [action], targeting: { creatures: 1, range: 30, side: enemy }"
        val expected = listOf(NotPlayedYet("activations.0.resolution.dc", "dc"), NotPlayedYet("activations.1.resolution.onSuccessDamage", "none"))

        // When
        val actual = activations(
            "$foe, resolution: { kind: save, ability: dex, dc: { base: 8, add: [{ kind: proficiency }] }, damage: [{ amount: { dice: 2d6 }, type: fire }], onSuccessDamage: half }",
            "$foe, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d6 }, type: fire }], onSuccessDamage: none }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage and standing still before moving play as steady aim`() {
        // Given
        val expected = listOf(Feature.Activation.Effect.SteadyAim)

        // When
        val actual = activations(
            "cost: [bonusAction], unmoved: true, targeting: { self: true }, resolution: { kind: automatic, effects: [$advantageThisTurn, $standingStill] }",
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage and standing still without waiting to move are told`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution", "resolution"))

        // When
        val actual = activations(
            "cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic, effects: [$advantageThisTurn, $standingStill] }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one more action alone plays as itself`() {
        // Given
        val expected = listOf(Feature.Activation.Effect.ExtraAction)

        // When
        val actual = activations("cost: [], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: extraAction }] }")
            .activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one more action beside healing is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution", "resolution"))

        // When
        val actual = activations(
            "cost: [], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: extraAction }, { kind: heal, amount: { dice: 1d4 } }] }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack and an effect of a kind not played are told by their kinds`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution", "attack"), NotPlayedYet("activations.1.resolution.effects.0", "dash"))

        // When
        val actual = activations(
            "cost: [action], targeting: { self: true }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d4 }, type: fire }] }",
            "cost: [action], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: dash }] }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
