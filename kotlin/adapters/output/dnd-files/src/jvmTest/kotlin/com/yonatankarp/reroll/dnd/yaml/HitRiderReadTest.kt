package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Attack.OnHit
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a spell attack's hit leaves that the rules play besides Advantage and later damage: no healing until the end of
// the caster's next turn, as Chill Touch's, and no Opportunity Attacks until the target's own next turn starts, as
// Shocking Grasp's. Lasting to another moment, or limiting anything else, is told and the spell plays without it.

/**
 * What is told of a spell attack at a foe within 120 feet whose hit leaves [onHit], whether the spell plays, and what
 * its hit then leaves.
 */
private fun aHitLeaving(onHit: String): Triple<List<NotPlayedYet>, Boolean, Any?> =
    aSpellCast("cost: [action, slot], $ONE_FOE, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [$onHit] }")
        .let { Triple(it.notPlayed.drop(2), it.spell != null, it.spell?.let { spell -> seen(spell).resolves[4] }) }

class HitRiderReadTest {
    @Test
    fun `no healing until the end of the caster's next turn plays`() {
        // Given
        val expected = Triple(emptyList<NotPlayedYet>(), true, OnHit.NoHealing)

        // When
        val actual = aHitLeaving("{ kind: modifier, modifier: { kind: noHealing }, duration: { until: yourNextTurnEnd } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no healing until the target's next turn ends is told at its duration`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.duration", "duration")), true, null)

        // When
        val actual = aHitLeaving("{ kind: modifier, modifier: { kind: noHealing }, duration: { until: itsNextTurnEnd } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no opportunity attacks until the target's next turn starts plays`() {
        // Given
        val expected = Triple(emptyList<NotPlayedYet>(), true, OnHit.NoOpportunityAttacks)

        // When
        val actual = aHitLeaving(
            "{ kind: modifier, modifier: { kind: actionLimit, noOpportunityAttacks: true }, duration: { until: itsNextTurnStart } }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no opportunity attacks until the end of the caster's next turn is told at its duration`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.duration", "duration")), true, null)

        // When
        val actual = aHitLeaving(
            "{ kind: modifier, modifier: { kind: actionLimit, noOpportunityAttacks: true }, duration: { until: yourNextTurnEnd } }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no opportunity attacks with no reactions besides is told at the other limit`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.modifier.noReactions", "noReactions")), true, null)

        // When
        val actual = aHitLeaving(
            "{ kind: modifier, modifier: { kind: actionLimit, noOpportunityAttacks: true, noReactions: true }, duration: { until: itsNextTurnStart } }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a limit on actions with no bar on opportunity attacks is told whole, with its own limit`() {
        // Given
        val expected = Triple(
            listOf(
                NotPlayedYet("activation.resolution.onHit.0.modifier", "actionLimit"),
                NotPlayedYet("activation.resolution.onHit.0.modifier.oneAction", "oneAction"),
            ),
            true,
            null,
        )

        // When
        val actual = aHitLeaving("{ kind: modifier, modifier: { kind: actionLimit, oneAction: true }, duration: { until: itsNextTurnStart } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a limit on actions that limits nothing is told whole`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.modifier", "actionLimit")), true, null)

        // When
        val actual = aHitLeaving("{ kind: modifier, modifier: { kind: actionLimit }, duration: { until: itsNextTurnStart } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider the rules don't play is told and the spell plays without it`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.modifier", "deathWard")), true, null)

        // When
        val actual = aHitLeaving("{ kind: modifier, modifier: { kind: deathWard }, duration: { until: yourNextTurnEnd } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bar on opportunity attacks written false is refused`() {
        // Given
        val expected = listOf("0.activation.resolution.onHit.0.modifier.noOpportunityAttacks: Invalid option: expected one of \"true\"")

        // When
        val actual = toldOfASpellWith(
            "level: 1, duration: instantaneous, activation: { cost: [action, slot], $ONE_FOE, resolution: { kind: attack, attack: { type: spell }, " +
                "damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: { kind: actionLimit, noOpportunityAttacks: false }, " +
                "duration: { until: itsNextTurnStart } }] } }",
        )

        // Then
        assertEquals(expected, actual)
    }
}
