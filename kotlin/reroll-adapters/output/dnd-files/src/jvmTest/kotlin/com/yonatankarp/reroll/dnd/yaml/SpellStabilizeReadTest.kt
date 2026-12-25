package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A cantrip that makes a dying ally Stable plays as a gift of its own, its range doubling each time it grows where its
// cantrip step says so; at a foe it is told and does not play, and a range that grows another way is told and the
// spell plays at the range written.

private const val SPARING = "level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 15, side: ally }, resolution: { kind: automatic, damage: [], effects: [{ kind: stabilize }] } }"

class SpellStabilizeReadTest {
    @Test
    fun `a cantrip that makes a dying ally stable plays as that gift to one ally`() {
        // Given
        val expected = listOf("gives", Spell.Side.Allies, Spell.Resolution.Automatic.Stabilize)

        // When
        val actual = aSpellWith(SPARING).spell?.let { seen(it).resolves }?.let { listOf(it[0], it[1], it[3]) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its range doubles at each tier where its cantrip step doubles it`() {
        // Given
        val expected = listOf(15, 30, 60, 120)

        // When
        val actual = aSpellWith("$SPARING, cantrip: { perTier: { doubleRange: true } }").spell?.let { spell -> CantripTier.entries.map(spell::rangeAt) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its range stays as written at every tier without the step`() {
        // Given
        val expected = listOf(15, 15, 15, 15)

        // When
        val actual = aSpellWith(SPARING).spell?.let { spell -> CantripTier.entries.map(spell::rangeAt) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each stabilizing or doubling the rules do not play is told where it is written`() {
        // Given
        val rows = mapOf(
            "a stabilizing at a foe is told at its targeting" to (SPARING.replace("side: ally", "side: enemy") to (listOf(NotPlayedYet("activation.targeting", "targeting")) to false)),
            "a doubling written false is told and the range stays" to ("$SPARING, cantrip: { perTier: { doubleRange: false } }" to (listOf(NotPlayedYet("cantrip.perTier.doubleRange", "doubleRange")) to true)),
            "a doubling every so many levels is told and the range stays" to ("$SPARING, cantrip: { perTier: { doubleRange: true, every: 2 } }" to (listOf(NotPlayedYet("cantrip.perTier.every", "every")) to true)),
            "a doubling of a spell attack's range is told at its step" to ("level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, $A_SPELL_ATTACK }, cantrip: { perTier: { doubleRange: true } }" to (listOf(NotPlayedYet("cantrip.perTier", "doubleRange")) to true)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aSpellWith(row.first).let { it.notPlayed.drop(1) to (it.spell != null) } }

        // Then
        assertRows(expected, actual)
    }
}
