package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell attack plays with its dice, what a hit leaves and half on a miss; a rider on a hit or a miss is told and left off; anything else is told and the spell does not play.
class SpellAttackReadTest {
    @Test
    fun `each part of a spell attack the rules do not play is told`() {
        // Given
        val rows = mapOf(
            "a spell attack made as a weapon attack is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: weapon }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.resolution.attack.type", "weapon")) to null)),
            "a spell attack with a bonus of its own is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell, flatBonus: 2 }, damage: [{ amount: { dice: 1d10 }, type: fire }] }" to (listOf(NotPlayedYet("activation.resolution.attack.flatBonus", "flatBonus")) to null)),
            "a spell attack of two damages is told at its damage" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }, { amount: { dice: 1d4 }, type: cold }] }" to (listOf(NotPlayedYet("activation.resolution.damage", "damage")) to null)),
            "damage with a bonus is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10, bonus: { base: 2 } }, type: fire }] }" to (listOf(NotPlayedYet("activation.resolution.damage.0.amount.bonus", "bonus")) to null)),
            "a type to pick written twice is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire, types: [fire, cold, fire] }] }" to (listOf(NotPlayedYet("activation.resolution.damage.0.types", "types")) to null)),
            "a leap with no limit is told whole" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], leap: { feet: 30 } }" to (listOf(NotPlayedYet("activation.resolution.leap", "leap")) to null)),
            "two riders on a hit the rules play are told at the hit" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: { kind: advantage, on: attacksAgainst, once: true }, duration: { until: yourNextTurnEnd } }, { kind: modifier, modifier: { kind: lingeringDamage, when: turnEnd, damage: [{ amount: { dice: 2d4 }, type: acid }], once: true }, duration: { until: yourNextTurnEnd } }] }" to (listOf(NotPlayedYet("activation.resolution.onHit", "onHit")) to null)),
            "any other key of a spell attack is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], drain: { resource: x } }" to (listOf(NotPlayedYet("activation.resolution.drain", "drain")) to null)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aSpellCast(row.first).let { it.notPlayed.drop(1) to it.spell } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each part of a spell attack the rules leave off is told and the spell plays without it`() {
        // Given
        val rows = mapOf(
            "advantage against the target that lasts to another moment is told and the spell plays without it" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: { kind: advantage, on: attacksAgainst, once: true }, duration: { until: yourNextTurnStart } }] }" to Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.duration", "duration")), true, null)),
            "advantage on more than the next attack against the target is told and the spell plays without it" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: { kind: advantage, on: attacksAgainst }, duration: { until: yourNextTurnEnd } }] }" to Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.modifier", "advantage")), true, null)),
            "damage at the start of the target's turn is told and the spell plays without it" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: { kind: lingeringDamage, when: turnStart, damage: [{ amount: { dice: 2d4 }, type: acid }], once: true }, duration: { until: yourNextTurnEnd } }] }" to Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.modifier.when", "turnStart")), true, null)),
            "a miss's effects are told and the spell plays without them" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onMiss: [{ kind: stabilize }] }" to Triple(listOf(NotPlayedYet("activation.resolution.onMiss", "onMiss")), true, null)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aSpellCast(row.first).let { Triple(it.notPlayed.drop(1), it.spell != null, it.spell?.let { spell -> seen(spell).resolves[4] }) } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `the types its caster picks from are kept in the order written`() {
        // Given
        val expected = listOf(DamageType.Fire, DamageType.Cold)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire, types: [fire, cold] }] }").spell?.let { seen(it).resolves[6] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a leap as often as the slot's level is kept with its feet`() {
        // Given
        val expected = Spell.Resolution.Attack.Leap(30)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 3d8 }, type: acid }], leap: { feet: 30, max: slotLevel } }").spell?.let { seen(it).resolves[7] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip's leap is told and the cantrip does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.leap", "leap")) to null

        // When
        val actual = aSpellWith("level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], leap: { feet: 30, max: slotLevel } } }")
            .let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half the damage on a miss is kept`() {
        // Given
        val expected = true

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], missDamage: half }").spell?.let { seen(it).resolves[5] }

        // Then
        assertEquals(expected, actual)
    }
}
