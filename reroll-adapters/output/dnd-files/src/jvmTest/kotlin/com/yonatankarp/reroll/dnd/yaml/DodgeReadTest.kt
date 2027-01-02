package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature taken with the Reaction alone when an attack roll hits its user (`hitByAttack: true`), on itself, halving
// the damage (`reduceDamage` with `halve: true`), plays as Uncanny Dodge, and cutting it by an amount, as Deflect
// Attacks; any other cost, reach or resolution is told.

private const val WHEN_HIT = "trigger: { hitByAttack: true }"

private const val ITSELF = "targeting: { self: true }"

private const val HALVED = "resolution: { kind: automatic, effects: [{ kind: reduceDamage, halve: true }] }"

private const val CUT = "resolution: { kind: automatic, effects: [{ kind: reduceDamage, amount: { dice: 1d10 } }] }"

private fun aDodge(keys: String): FeatureEntry = aFeatureWith("activations: [{ $keys }]")

private fun FeatureEntry.read() = passives.map(::seen) to notPlayed

private fun told(key: String, piece: String = key) = emptyList<Any>() to listOf(NotPlayedYet("activations.0.$key", piece))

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
    fun `the shipped deflect attacks plays as cutting a bludgeoning, piercing or slashing hit by 1d10, its throw back told`() {
        // Given: 1d10 plus the creature's Dexterity modifier, 3, and its levels in the class, 7
        val expected = listOf("cuts a hit" to listOf(DiceExpression(1, Die.D10), 10, setOf(DamageType.Bludgeoning, DamageType.Piercing, DamageType.Slashing))) to
            listOf(NotPlayedYet("activations.0.resolution.effects.0.deflect", "deflect"))

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/deflect-attacks").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped deflect energy gives deflect attacks' cut against any type in its place, its throw back told`() {
        // Given
        val expected = listOf(
            "replaces the cut of srd52:feature/deflect-attacks" to ("cuts a hit" to listOf(DiceExpression(1, Die.D10), 10, emptySet<DamageType>())),
        ) to listOf(NotPlayedYet("activations.0.resolution.effects.0.deflect", "deflect"))

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/deflect-energy").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an override of a feature used on a turn is told at its overrides`() {
        // Given
        val expected = NotPlayedYet("overrides", "overrides")

        // When
        val actual = aFeatureWith(
            "overrides: { feature: srd52:feature/second-wind }, activations: [{ cost: [bonusAction], targeting: { self: true }, " +
                "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d10 } }] } }]",
        ).notPlayed.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cut taken against any type of damage plays against any`() {
        // Given
        val expected = listOf("cuts a hit" to listOf(DiceExpression(1, Die.D10), 0, emptySet<DamageType>())) to emptyList<NotPlayedYet>()

        // When
        val actual = aDodge("cost: [reaction], $WHEN_HIT, $ITSELF, $CUT").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cut taken only against ranged attacks is told at its trigger`() {
        // Given
        val expected = told("trigger", "ranged")

        // When
        val actual = aDodge("cost: [reaction], trigger: { hitByAttack: true, ranged: true }, $ITSELF, $CUT").read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cut for an ally is told at its targeting`() {
        // Given
        val expected = told("targeting")

        // When
        val actual = aDodge("cost: [reaction], $WHEN_HIT, targeting: { creatures: 1, range: 5, side: ally }, $CUT").read()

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
    fun `a dodge healing its user in place of lessening the damage is told at its resolution`() {
        // Given
        val expected = told("resolution.effects.0", "heal")

        // When
        val actual = aDodge("cost: [reaction], $WHEN_HIT, $ITSELF, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d10 } }] }")
            .read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge with a label plays, offered by its feature's name`() {
        // Given
        val expected = listOf(seen(Passive.HalvesAHit)) to emptyList<NotPlayedYet>()

        // When
        val actual = aDodge("cost: [reaction], label: Dodge, $WHEN_HIT, $ITSELF, $HALVED").read()

        // Then
        assertEquals(expected, actual)
    }
}
