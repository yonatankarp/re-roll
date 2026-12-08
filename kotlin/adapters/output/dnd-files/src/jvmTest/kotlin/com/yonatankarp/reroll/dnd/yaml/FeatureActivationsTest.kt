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

    private fun lasting(minutes: Int, modifier: String) = "{ kind: modifier, modifier: $modifier, duration: { minutes: $minutes } }"

    private val resisting = lasting(10, "{ kind: resistance, damage: fire }")

    private val stronger = lasting(10, "{ kind: damageBonus, ability: str, amount: { bonus: { base: 3 } } }")

    private val endingConcentration = "{ kind: endConcentration }"

    private fun lastingSelf(vararg effects: String) =
        "cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic, effects: [${effects.joinToString()}] }"

    @Test
    fun `changes lasting the same minutes play together with concentration ended after them`() {
        // Given
        val expected = listOf(
            listOf(10, true, false, listOf(Feature.Activation.Effect.Lasting.Change.Resistance(DamageType.Fire), "damage bonus" to (Ability.Strength to 3))),
        )

        // When
        val actual = seen(activations(lastingSelf(resisting, stronger, endingConcentration))).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on spell attacks and a bonus to the spell save dc last as written`() {
        // Given
        val expected = listOf(
            listOf(1, false, false, listOf(Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks, "spell save dc bonus" to 2)),
        )

        // When
        val actual = seen(
            activations(
                lastingSelf(
                    lasting(1, "{ kind: advantage, on: attacks, spellAttacks: true }"),
                    lasting(1, "{ kind: bonus, to: spellDc, amount: { bonus: { base: 2 } } }"),
                ),
            ),
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on every attack is told`() {
        // Given
        val expected = listOf("advantage")

        // When
        val actual = activations(lastingSelf(lasting(1, "{ kind: advantage, on: attacks }"))).notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on spell attacks with one ability is told`() {
        // Given
        val expected = listOf("advantage")

        // When
        val actual = activations(lastingSelf(lasting(1, "{ kind: advantage, on: attacks, spellAttacks: true, ability: int }"))).notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on the checks of one ability for spell attacks is told`() {
        // Given
        val expected = listOf("advantage")

        // When
        val actual = activations(lastingSelf(lasting(1, "{ kind: advantage, on: checks, ability: str, spellAttacks: true }"))).notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to anything but the spell save dc is told`() {
        // Given
        val expected = listOf("ac")

        // When
        val actual = activations(lastingSelf(lasting(1, "{ kind: bonus, to: ac, amount: { bonus: { base: 2 } } }"))).notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changes that spend a rage are extended turn by turn`() {
        // Given
        val expected = listOf(listOf(10, false, true, listOf(Feature.Activation.Effect.Lasting.Change.Resistance(DamageType.Fire))))

        // When
        val actual = seen(
            activations("cost: [bonusAction, { resource: rage }], targeting: { self: true }, resolution: { kind: automatic, effects: [$resisting] }"),
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changes that spend another pool are not extended`() {
        // Given
        val expected = listOf(listOf(10, false, false, listOf(Feature.Activation.Effect.Lasting.Change.Resistance(DamageType.Fire))))

        // When
        val actual = seen(
            activations("cost: [bonusAction, { resource: sorcery }], targeting: { self: true }, resolution: { kind: automatic, effects: [$resisting] }"),
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on the checks and the saves of one ability and no spells last as written`() {
        // Given
        val expected = listOf(
            listOf(
                1, false, false,
                listOf(
                    Feature.Activation.Effect.Lasting.Change.AdvantageOnChecks(Ability.Dexterity),
                    Feature.Activation.Effect.Lasting.Change.AdvantageOnSaves(Ability.Wisdom),
                    Feature.Activation.Effect.Lasting.Change.NoSpells,
                ),
            ),
        )

        // When
        val actual = seen(
            activations(
                lastingSelf(
                    lasting(1, "{ kind: advantage, on: checks, ability: dex }"), lasting(1, "{ kind: advantage, on: saves, ability: wis }"),
                    lasting(1, "{ kind: actionLimit, noSpells: true }"),
                ),
            ),
        ).activations.map { it.effect }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changes lasting different minutes are told`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution", "resolution"))

        // When
        val actual = activations(lastingSelf(resisting, lasting(1, "{ kind: resistance, damage: cold }"))).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `concentration ended before the changes is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution", "resolution"))

        // When
        val actual = activations(lastingSelf(endingConcentration, resisting)).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `concentration ended alone is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.resolution", "resolution"))

        // When
        val actual = activations(lastingSelf(endingConcentration)).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage bonus with no ability, advantage on every save and a limit beside no spells are told`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activations.0.resolution.effects.0.modifier", "damageBonus"),
            NotPlayedYet("activations.0.resolution.effects.1.modifier", "advantage"),
            NotPlayedYet("activations.0.resolution.effects.2.modifier.oneAction", "oneAction"),
        )

        // When
        val actual = activations(
            lastingSelf(
                lasting(10, "{ kind: damageBonus, amount: { bonus: { base: 2 } } }"), lasting(10, "{ kind: advantage, on: saves }"),
                lasting(10, "{ kind: actionLimit, noSpells: true, oneAction: true }"),
            ),
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lasting change held with concentration or a rolled damage bonus is told`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activations.0.resolution.effects.0.duration.concentration", "concentration"),
            NotPlayedYet("activations.0.resolution.effects.1.modifier.amount.dice", "dice"),
        )

        // When
        val actual = activations(
            lastingSelf(
                "{ kind: modifier, modifier: { kind: resistance, damage: fire }, duration: { minutes: 1, concentration: true } }",
                lasting(1, "{ kind: damageBonus, ability: str, amount: { dice: 1d4, bonus: { base: 2 } } }"),
            ),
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
