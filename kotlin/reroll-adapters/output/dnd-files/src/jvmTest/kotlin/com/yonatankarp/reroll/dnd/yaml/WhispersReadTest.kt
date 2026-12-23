package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A save at one foe whose success takes half the damage, and whose failure sends the foe fleeing from the caster with
// its Reaction: what Dissonant Whispers needs. A move toward the foe's nearest foe, or of half its Speed, is told and
// the spell plays without it.

/** Whispers at one foe: a Wisdom save against 3d6 Psychic, halved on a success, leaving [onFail] on a failure. */
private fun whispers(onFail: String = "") = aSpellCast(
    "cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: save, ability: wis, " +
        "dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 3d6 }, type: psychic }], onSuccessDamage: half, " +
        "onFail: [$onFail] }",
)

/** The spell read's failed save, when it plays and deals damage. */
private fun SpellEntry.damages(): Spell.Resolution.Save.OnFail.Damages? =
    (spell?.resolves as? Spell.Resolution.Save)?.onFail as? Spell.Resolution.Save.OnFail.Damages

class WhispersReadTest {
    @Test
    fun `half the damage on a success at one foe plays`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to true

        // When
        val actual = whispers().let { it.notPlayed.drop(1) to it.damages()?.halved }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fleeing from the caster with its reaction on a failure plays`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to Rider.FleesWithItsReaction

        // When
        val actual = whispers("{ kind: reactionMove, away: true }").let { it.notPlayed.drop(1) to it.damages()?.rider }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each reaction move the rules do not play is told and the spell plays without it`() {
        // Given
        val rows = mapOf(
            "a move toward the nearest foe is told whole" to (
                "{ kind: reactionMove }" to listOf(NotPlayedYet("activation.resolution.onFail.0", "reactionMove"))
                ),
            "a move of half its speed is told at its half" to (
                "{ kind: reactionMove, away: true, half: true }" to listOf(NotPlayedYet("activation.resolution.onFail.0.half", "half"))
                ),
        )
        val expected = rows.mapValues { (_, row) -> Triple(row.second, true, null) }

        // When
        val actual = rows.eachRead { row ->
            whispers(row.first).let { Triple(it.notPlayed.drop(1), it.damages() != null, it.damages()?.rider) }
        }

        // Then
        assertRows(expected, actual)
    }
}
