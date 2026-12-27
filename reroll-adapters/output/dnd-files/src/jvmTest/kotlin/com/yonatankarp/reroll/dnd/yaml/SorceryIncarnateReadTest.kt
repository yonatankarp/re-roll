package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An activation used on a turn may spend several uses of its pool at a time (`count`), and may be used `insteadOf`
// another feature's pool, as Sorcery Incarnate's Innate Sorcery for 2 Sorcery Points is.

private const val LEAVES_A_MINUTE = "targeting: { self: true }, resolution: { kind: automatic, effects: [" +
    "{ kind: modifier, modifier: { kind: advantage, on: attacks, spellAttacks: true }, duration: { minutes: 1 } }] }"

private const val STRIKE = "targeting: { creatures: 1, range: 5, side: enemy }, " +
    "resolution: { kind: attack, attack: { type: weapon, ability: dex, unarmed: true }, damage: [{ amount: { dice: 1d6 }, type: bludgeoning }] }"

class SorceryIncarnateReadTest {
    @Test
    fun `the shipped sorcery incarnate spends two sorcery points instead of innate sorcery, told only its double metamagic`() {
        // Given
        val expected = listOf(listOf(Feature.Activation.Spend(Pool.of("sorcery-points"), 2)) to Pool.of("innate-sorcery")) to
            listOf(NotPlayedYet("passives.0", "doubleMetamagic"))

        // When
        val read = shipped<FeatureEntry>("srd52:feature/sorcery-incarnate")
        val actual = read.activations.map { it.spends to it.insteadOf } to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pool written with no count spends one use and stands in for no other`() {
        // Given
        val expected = listOf(listOf(Feature.Activation.Spend(Pool.of("points"), 1)) to null)

        // When
        val read = aFeatureWith("activations: [{ cost: [bonusAction, { resource: points }], $LEAVES_A_MINUTE }]")
        val actual = read.activations.map { it.spends to it.insteadOf }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a count of no uses is refused`() {
        // Given
        val expected = true

        // When
        val told = toldOfAFeatureWith("activations: [{ cost: [bonusAction, { resource: points, count: 0 }], $LEAVES_A_MINUTE }]")
        val actual = told.any { "count" in it }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unarmed strike used instead of another pool is told and left out`() {
        // Given
        val expected = 0 to listOf(NotPlayedYet("activations.0.insteadOf", "insteadOf"))

        // When
        val read = aFeatureWith("activations: [{ cost: [bonusAction], insteadOf: ki, armor: none, wielding: monkWeapon, $STRIKE }]")
        val actual = read.activations.size to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swap at initiative used instead of another pool is told and left out`() {
        // Given
        val expected = Triple(emptyList<Passive>(), 0, listOf(NotPlayedYet("activations.0.insteadOf", "insteadOf")))

        // When
        val read = aFeatureWith(
            "activations: [{ cost: [], trigger: { initiative: true }, insteadOf: ki, targeting: { self: true }, " +
                "resolution: { kind: automatic, effects: [{ kind: swapInitiative }] } }]",
        )
        val actual = Triple(read.passives, read.activations.size, read.notPlayed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a count of uses outside a way of using a feature on a turn is told, as on lucky's points`() {
        // Given
        val expected = Triple(0, 0, true)

        // When
        val read = aFeatureWith(
            "activations: [{ cost: [{ resource: luck, count: 2 }], trigger: { rolled: { rolls: [attack], by: self }, before: true }, " +
                "targeting: { self: true }, resolution: { kind: automatic, effects: [] } }]",
        )
        val actual = Triple(read.passives.size, read.activations.size, read.notPlayed.any { it.piece == "count" })

        // Then
        assertEquals(expected, actual)
    }
}
