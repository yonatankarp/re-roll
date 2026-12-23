package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// `notSelf` on a targeting of creatures (#345): "another creature". It plays on a feature's ally activation and on a
// spell's ally targeting, is no longer told, and anything but true or false is refused with a finding naming it.

private const val HEAL = "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d8 } }] }"

private fun anAllyFeature(notSelf: String) = aFeatureWith(
    "activations: [{ cost: [action], targeting: { creatures: 1, range: 30, side: ally$notSelf }, $HEAL }]",
)

private fun anAllySpell(notSelf: String) = aSpellWith(
    "level: 1, duration: instantaneous, upcast: { perSlotLevel: { addDice: 2d8 } }, " +
        "activation: { cost: [action, slot], targeting: { creatures: 1, range: touch, side: ally$notSelf }, " +
        "resolution: { kind: automatic, damage: [], effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }] } }",
)

class NotSelfReadTest {
    @Test
    fun `a feature reaching another ally plays, leaving its user out`() {
        // Given
        val expected = Feature.Activation.Reach.Ally(30, notSelf = true) to emptyList<String>()

        // When
        val feature = anAllyFeature(", notSelf: true")
        val actual = feature.activations.single().reaches to feature.notPlayed.map { it.at }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `notSelf false is the same as none`() {
        // Given
        val expected = Feature.Activation.Reach.Ally(30)

        // When
        val actual = anAllyFeature(", notSelf: false").activations.single().reaches

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `notSelf written as anything but true or false is refused`() {
        // Given
        val expected = "activations.0.targeting.notSelf"

        // When
        val actual = toldOfAFeatureWith(
            "activations: [{ cost: [action], targeting: { creatures: 1, range: 30, side: ally, notSelf: maybe }, $HEAL }]",
        )

        // Then
        assertEquals(1, actual.size)
        assertTrue(expected in actual.single() && "expected true or false" in actual.single(), actual.single())
    }

    @Test
    fun `a spell on another ally strikes other allies`() {
        // Given
        val expected = Spell.Side.OtherAllies to emptyList<String>()

        // When
        val spell = anAllySpell(", notSelf: true")
        val actual = (requireNotNull(spell.spell) { spell.notPlayed.toString() }.resolves as Spell.Resolution.Automatic.Gives).side to
            spell.notPlayed.map { it.at }.filter { it.startsWith("activation") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell writing notSelf maybe is refused`() {
        // Given
        val expected = "activation.targeting.notSelf"

        // When
        val actual = toldOfASpellWith(
            "level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: touch, " +
                "side: ally, notSelf: maybe }, resolution: { kind: automatic, damage: [], effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }] } }",
        )

        // Then
        assertEquals(1, actual.size)
        assertTrue(expected in actual.single() && "expected true or false" in actual.single(), actual.single())
    }
}
