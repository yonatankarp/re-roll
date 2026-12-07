package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell attack plays with its dice, what a hit leaves and half on a miss; a rider on a hit or a miss is told and left off; anything else is told and the spell does not play.
class SpellAttackReadTest {
    @Test
    fun `a spell attack made as a weapon attack is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.attack.type", "weapon")) to null

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: weapon }, damage: [{ amount: { dice: 1d10 }, type: fire }] }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack with a bonus of its own is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.attack.flatBonus", "flatBonus")) to null

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell, flatBonus: 2 }, damage: [{ amount: { dice: 1d10 }, type: fire }] }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack of two damages is told at its damage`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.damage", "damage")) to null

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }, { amount: { dice: 1d4 }, type: cold }] }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage with a bonus is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.damage.0.amount.bonus", "bonus")) to null

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10, bonus: { base: 2 } }, type: fire }] }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage of a type picked is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.damage.0.types", "types")) to null

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire, types: [fire, cold] }] }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider on a hit is told and the spell plays without it`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.modifier", "noHealing")), true, null)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: { kind: noHealing }, duration: { until: yourNextTurnEnd } }] }").let { Triple(it.notPlayed.drop(2), it.spell != null, it.spell?.let { spell -> seen(spell).resolves[4] }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage against the target that lasts to another moment is told and the spell plays without it`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.duration", "duration")), true, null)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: { kind: advantage, on: attacksAgainst, once: true }, duration: { until: yourNextTurnStart } }] }").let { Triple(it.notPlayed.drop(2), it.spell != null, it.spell?.let { spell -> seen(spell).resolves[4] }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on more than the next attack against the target is told and the spell plays without it`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.modifier", "advantage")), true, null)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: { kind: advantage, on: attacksAgainst }, duration: { until: yourNextTurnEnd } }] }").let { Triple(it.notPlayed.drop(2), it.spell != null, it.spell?.let { spell -> seen(spell).resolves[4] }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage at the start of the target's turn is told and the spell plays without it`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onHit.0.modifier.when", "turnStart")), true, null)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: { kind: lingeringDamage, when: turnStart, damage: [{ amount: { dice: 2d4 }, type: acid }], once: true }, duration: { until: yourNextTurnEnd } }] }").let { Triple(it.notPlayed.drop(2), it.spell != null, it.spell?.let { spell -> seen(spell).resolves[4] }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two riders on a hit the rules play are told at the hit`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onHit", "onHit")) to null

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: { kind: advantage, on: attacksAgainst, once: true }, duration: { until: yourNextTurnEnd } }, { kind: modifier, modifier: { kind: lingeringDamage, when: turnEnd, damage: [{ amount: { dice: 2d4 }, type: acid }], once: true }, duration: { until: yourNextTurnEnd } }] }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss's effects are told and the spell plays without them`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onMiss", "onMiss")), true, null)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], onMiss: [{ kind: stabilize }] }").let { Triple(it.notPlayed.drop(2), it.spell != null, it.spell?.let { spell -> seen(spell).resolves[4] }) }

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

    @Test
    fun `any other key of a spell attack is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.drain", "drain")) to null

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }], drain: { resource: x } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
