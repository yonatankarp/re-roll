package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// Martial Arts as read (SRD 5.2.1 Monk): its rider on Monk weapons and the Unarmed Strike plays as Dexterity and the
// martialArtsDie, and an Unarmed Strike with Dexterity plays only with the gate the feature prints, no armour or
// Shield (`armor: none`) and only Monk weapons (`wielding: monkWeapon`). With the Bonus Action it is the Bonus Unarmed
// Strike; with the action, the Unarmed Strike any creature makes, which needs no way of using the feature.

private const val STRIKE = "resolution: { kind: attack, attack: { type: weapon, ability: dex, unarmed: true }, " +
    "damage: [{ amount: { dice: 1d6, dieSize: martialArtsDie }, type: bludgeoning }] }"

private const val AT_A_FOE = "targeting: { creatures: 1, range: 5, side: enemy }"

/** A feature whose one activation costs [cost], with [keys] beside, and strikes. */
private fun aStrikeWith(cost: String, keys: String = "armor: none, wielding: monkWeapon"): FeatureEntry =
    aFeatureWith("activations: [{ cost: [$cost], $keys, $AT_A_FOE, $STRIKE }]")

private val BONUS_STRIKE = ActivationSeen(
    Feature.Activation.Cost.BonusAction, null, null, Feature.Activation.Reach.Foe(5), Feature.Activation.Effect.UnarmedStrike, false,
)

class MartialArtsReadTest {
    @Test
    fun `the shipped martial arts plays its rider and the bonus unarmed strike alone`() {
        // Given
        val expected = listOf<Any>(Passive.MartialArts(ScalingKey.of("martialArtsDie"))) to listOf(BONUS_STRIKE)

        // When
        val actual = seen(shipped<FeatureEntry>("srd52:feature/martial-arts")).let { it.passives to it.activations }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gated strike with the bonus action is the bonus unarmed strike, told nothing`() {
        // Given
        val expected = listOf(BONUS_STRIKE) to emptyList<NotPlayedYet>()

        // When
        val read = aStrikeWith("bonusAction")
        val actual = seen(read).activations to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gated strike with the action needs no activation and is told nothing`() {
        // Given
        val expected = emptyList<ActivationSeen>() to emptyList<NotPlayedYet>()

        // When
        val read = aStrikeWith("action")
        val actual = seen(read).activations to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a strike without both gate keys is told by its resolution and never plays`() {
        // Given
        val told = listOf(NotPlayedYet("activations.0.resolution", "attack"))
        val expected = listOf(emptyList<ActivationSeen>() to told, emptyList<ActivationSeen>() to told, emptyList<ActivationSeen>() to told)

        // When
        val actual = listOf("", "armor: none", "wielding: monkWeapon").map { keys ->
            aFeatureWith("activations: [{ cost: [bonusAction], ${keys.ifEmpty { "unmoved: false" }}, $AT_A_FOE, $STRIKE }]")
        }.map { seen(it).activations to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gate key of any other value is refused`() {
        // Given
        val expected = listOf(
            listOf("0.activations.0.armor: must be \"none\""),
            listOf("0.activations.0.wielding: must be \"monkWeapon\""),
        )

        // When
        val actual = listOf("armor: light, wielding: monkWeapon", "armor: none, wielding: anyWeapon").map { keys ->
            toldOfAFeatureWith("activations: [{ cost: [bonusAction], $keys, $AT_A_FOE, $STRIKE }]")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gated strike taking two parts of the turn, and the gate on an effect that is no strike, are told`() {
        // Given
        val expected = listOf(
            emptyList<ActivationSeen>() to listOf(NotPlayedYet("activations.0.cost", "cost")),
            emptyList<ActivationSeen>() to listOf(NotPlayedYet("activations.0.armor", "armor"), NotPlayedYet("activations.0.wielding", "wielding")),
        )

        // When
        val actual = listOf(
            aStrikeWith("action, bonusAction"),
            aFeatureWith(
                "activations: [{ cost: [bonusAction], armor: none, wielding: monkWeapon, targeting: { self: true }, " +
                    "resolution: { kind: automatic, effects: [{ kind: extraAction }] } }]",
            ),
        ).map { seen(it).activations to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack that is no plain dexterous unarmed strike is told whole as before, its gate with it`() {
        // Given
        val expected = listOf("resolution" to "attack", "armor" to "armor", "wielding" to "wielding")
            .map { (at, piece) -> NotPlayedYet("activations.0.$at", piece) }

        // When
        val actual = aFeatureWith(
            "activations: [{ cost: [bonusAction], armor: none, wielding: monkWeapon, $AT_A_FOE, resolution: { kind: attack, " +
                "attack: { type: weapon, ability: str, unarmed: true }, damage: [{ amount: { dice: 1d6 }, type: bludgeoning }] } }]",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dexterous unarmed strike with a rider on its hit is told whole as before, its gate with it`() {
        // Given
        val expected = listOf("resolution" to "attack", "armor" to "armor", "wielding" to "wielding")
            .map { (at, piece) -> NotPlayedYet("activations.0.$at", piece) }

        // When
        val actual = aFeatureWith(
            "activations: [{ cost: [bonusAction], armor: none, wielding: monkWeapon, $AT_A_FOE, resolution: { kind: attack, " +
                "attack: { type: weapon, ability: dex, unarmed: true }, damage: [{ amount: { dice: 1d6 }, type: bludgeoning }], " +
                "onHit: [{ kind: condition, condition: prone }] } }]",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon rider other than martial arts' is told whole`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("passives.0", "weaponRider"))

        // When
        val read = aFeatureWithPassives("{ kind: weaponRider, with: rangedWeapon, attack: 2 }")
        val actual = seen(read).passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `martial arts' rider with more written tells the rest and plays nothing`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("passives.0.reach", "reach"))

        // When
        val read = aFeatureWithPassives("{ kind: weaponRider, with: monkWeapon, ability: dex, dieAtLeast: martialArtsDie, armor: none, reach: 10 }")
        val actual = seen(read).passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `martial arts' rider for light armour is told whole`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("passives.0", "weaponRider"))

        // When
        val read = aFeatureWithPassives("{ kind: weaponRider, with: monkWeapon, ability: dex, dieAtLeast: martialArtsDie, armor: light }")
        val actual = seen(read).passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gated strike at an ally is told at its targeting and plays nothing`() {
        // Given
        val expected = emptyList<ActivationSeen>() to listOf(NotPlayedYet("activations.0.targeting", "targeting"))

        // When
        val read = aFeatureWith(
            "activations: [{ cost: [bonusAction], armor: none, wielding: monkWeapon, " +
                "targeting: { creatures: 1, range: 5, side: ally }, $STRIKE }]",
        )
        val actual = seen(read).activations to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gated strike with a label is told at its label and plays nothing`() {
        // Given
        val expected = emptyList<ActivationSeen>() to listOf(NotPlayedYet("activations.0.label", "label"))

        // When
        val read = aStrikeWith("bonusAction", "armor: none, wielding: monkWeapon, label: Flurry")
        val actual = seen(read).activations to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
