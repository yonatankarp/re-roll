package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Attack.OnHit
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A condition a spell attack's hit gives, as Ray of Sickness's Poisoned: until the end of the caster's next turn it
// plays; lasting to another moment, ending otherwise or written with no duration, it is told and the spell plays
// without it.

/** What is told of a spell attack at a foe whose hit leaves [onHit], whether the spell plays, and what its hit leaves. */
private fun aHitLeaving(onHit: String): Triple<List<NotPlayedYet>, Boolean, Any?> =
    aSpellCast("cost: [action, slot], $ONE_FOE, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 2d8 }, type: poison }], onHit: [$onHit] }")
        .let { Triple(it.notPlayed.drop(2), it.spell != null, it.spell?.let { spell -> seen(spell).resolves[4] }) }

class HitConditionReadTest {
    @Test
    fun `poisoned until the end of the caster's next turn plays`() {
        // Given
        val expected = Triple(emptyList<NotPlayedYet>(), true, OnHit.Afflicts(Condition.Poisoned))

        // When
        val actual = aHitLeaving("{ kind: applyCondition, condition: poisoned, duration: { until: yourNextTurnEnd } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each condition the rules do not play this way is told and the spell plays without it`() {
        // Given
        val rows = mapOf(
            "lasting to the start of the caster's next turn is told at its duration" to (
                "{ kind: applyCondition, condition: frightened, duration: { until: yourNextTurnStart } }" to
                    listOf(NotPlayedYet("activation.resolution.onHit.0.duration", "duration"))
                ),
            "with no duration it is told whole" to (
                "{ kind: applyCondition, condition: poisoned }" to listOf(NotPlayedYet("activation.resolution.onHit.0", "applyCondition"))
                ),
            "ended by damage it is told" to (
                "{ kind: applyCondition, condition: poisoned, duration: { until: yourNextTurnEnd }, endsOnDamage: true }" to
                    listOf(NotPlayedYet("activation.resolution.onHit.0.endsOnDamage", "endsOnDamage"))
                ),
            "kept off by immunity to another condition it is told" to (
                "{ kind: applyCondition, condition: unconscious, duration: { until: yourNextTurnEnd }, immuneWith: poisoned }" to
                    listOf(NotPlayedYet("activation.resolution.onHit.0.immuneWith", "immuneWith"))
                ),
            "ending with another condition it is told" to (
                "{ kind: applyCondition, condition: unconscious, duration: { until: yourNextTurnEnd }, endsWith: poisoned }" to
                    listOf(NotPlayedYet("activation.resolution.onHit.0.endsWith", "endsWith"))
                ),
            "a grapple with its escape DC written is told at the escape DC" to (
                "{ kind: applyCondition, condition: grappled, duration: { until: yourNextTurnEnd }, escapeDc: 13 }" to
                    listOf(NotPlayedYet("activation.resolution.onHit.0.escapeDc", "escapeDc"))
                ),
        )
        val expected = rows.mapValues { (_, row) -> Triple(row.second, true, null) }

        // When
        val actual = rows.eachRead { row -> aHitLeaving(row.first) }

        // Then
        assertRows(expected, actual)
    }
}
