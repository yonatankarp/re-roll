package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a failed save against a damaging spell leaves besides the damage: Disadvantage on the creature's next attack roll
// before the end of its own next turn plays; any other rider is told, and the spell plays with its damage alone.

private fun aMockery(onFail: String) = aSpellCast(
    "cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: save, ability: wis, " +
        "dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d6 }, type: psychic }], onSuccessDamage: none, " +
        "onFail: [$onFail] }",
)

/** What a failed save against the spell read leaves besides its damage, when it plays. */
private fun SpellEntry.rider(): Rider? = ((spell?.resolves as? Spell.Resolution.Save)?.onFail as? Spell.Resolution.Save.OnFail.Damages)?.rider

private const val MOCKED = "{ kind: modifier, duration: { until: itsNextTurnEnd }, modifier: { kind: disadvantage, on: attacks, once: true } }"

class SaveRiderReadTest {
    @Test
    fun `disadvantage on the next attack roll before the end of the creature's next turn plays`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to Rider.DisadvantageOnItsNextAttack

        // When
        val actual = aMockery(MOCKED).let { it.notPlayed.drop(2) to it.rider() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each rider the rules do not play is told and the spell plays without it`() {
        // Given
        val rows = mapOf(
            "disadvantage on every attack is told" to (
                "{ kind: modifier, duration: { until: itsNextTurnEnd }, modifier: { kind: disadvantage, on: attacks } }" to
                    listOf(NotPlayedYet("activation.resolution.onFail.0.modifier", "disadvantage"))
                ),
            "disadvantage on saves is told at what it is on" to (
                "{ kind: modifier, duration: { until: itsNextTurnEnd }, modifier: { kind: disadvantage, on: saves, once: true } }" to
                    listOf(NotPlayedYet("activation.resolution.onFail.0.modifier.on", "saves"))
                ),
            "disadvantage on only some attacks is told" to (
                "{ kind: modifier, duration: { until: itsNextTurnEnd }, modifier: { kind: disadvantage, on: attacks, once: true, ranged: true } }" to
                    listOf(NotPlayedYet("activation.resolution.onFail.0.modifier.ranged", "ranged"))
                ),
            "disadvantage lasting to the start of the caster's next turn is told at its duration" to (
                "{ kind: modifier, duration: { until: yourNextTurnStart }, modifier: { kind: disadvantage, on: attacks, once: true } }" to
                    listOf(NotPlayedYet("activation.resolution.onFail.0.duration", "duration"))
                ),
            "disadvantage on attacks against it is told at what it is on" to (
                "{ kind: modifier, duration: { until: itsNextTurnEnd }, modifier: { kind: disadvantage, on: attacksAgainst, once: true } }" to
                    listOf(NotPlayedYet("activation.resolution.onFail.0.modifier.on", "attacksAgainst"))
                ),
            "disadvantage with an ability excepted is told" to (
                "{ kind: modifier, duration: { until: itsNextTurnEnd }, modifier: { kind: disadvantage, on: attacks, once: true, except: str } }" to
                    listOf(NotPlayedYet("activation.resolution.onFail.0.modifier.except", "except"))
                ),
            "disadvantage lasting to the end of the caster's next turn is told at its duration" to (
                "{ kind: modifier, duration: { until: yourNextTurnEnd }, modifier: { kind: disadvantage, on: attacks, once: true } }" to
                    listOf(NotPlayedYet("activation.resolution.onFail.0.duration", "duration"))
                ),
            "another modifier is told" to (
                "{ kind: modifier, duration: { until: itsNextTurnEnd }, modifier: { kind: vulnerability, damage: fire } }" to
                    listOf(NotPlayedYet("activation.resolution.onFail.0.modifier", "vulnerability"))
                ),
            "two riders are told at the failure" to (
                "$MOCKED, $MOCKED" to listOf(NotPlayedYet("activation.resolution.onFail", "onFail"))
                ),
        )
        val expected = rows.mapValues { (_, row) -> Triple(row.second, true, null) }

        // When
        val actual = rows.eachRead { row ->
            aMockery(row.first).let { Triple(it.notPlayed.drop(2), it.spell != null, it.rider()) }
        }

        // Then
        assertRows(expected, actual)
    }
}
