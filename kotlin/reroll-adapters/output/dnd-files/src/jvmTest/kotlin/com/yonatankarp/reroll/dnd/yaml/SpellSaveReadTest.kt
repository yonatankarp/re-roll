package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A save against the spell save DC plays with its damage or the condition it gives; what a failure leaves besides beyond
// the rider the rules play (SaveRiderReadTest) and who saves otherwise are told and left off; anything else is told and
// the spell does not play.
class SpellSaveReadTest {
    @Test
    fun `each part of a save the rules do not play is told`() {
        // Given
        val rows = mapOf(
            "a save against a set dc is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { base: 13 }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }" to (listOf(NotPlayedYet("activation.resolution.dc", "dc")) to null)),
            "half the damage on a success is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }], onSuccessDamage: half }" to (listOf(NotPlayedYet("activation.resolution.onSuccessDamage", "half")) to null)),
            "something a success does besides is told and the spell does not play" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }], onSuccessDamage: none, onSuccess: [{ kind: modifier }] }" to (listOf(NotPlayedYet("activation.resolution.onSuccess", "onSuccess")) to null)),
            "a save with advantage is told" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }], advantage: true }" to (listOf(NotPlayedYet("activation.resolution.advantage", "advantage")) to null)),
            "a save of two damages is told at its damage" to ("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }, { amount: { dice: 1d4 }, type: fire }] }" to (listOf(NotPlayedYet("activation.resolution.damage", "damage")) to null)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aSpellCast(row.first).let { it.notPlayed.drop(2) to it.spell } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `nothing written for a success besides plays`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to true

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }], onSuccessDamage: none, onSuccess: [] }").let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage on a success written as such plays`() {
        // Given
        val expected = true

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }], onSuccessDamage: none }").spell != null

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a failure leaves beside its damage is told and the spell plays without it`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.onFail.0", "stabilize")), true, Ability.Dexterity)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }], onFail: [{ kind: stabilize }] }").let { Triple(it.notPlayed.drop(2), it.spell != null, it.spell?.let { spell -> seen(spell).resolves[1] }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures that save otherwise are told and the spell plays without them`() {
        // Given
        val expected = Triple(listOf(NotPlayedYet("activation.resolution.edges", "edges")), true, Ability.Dexterity)

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }], edges: [{ creatureTypes: [undead], roll: succeed }] }").let { Triple(it.notPlayed.drop(2), it.spell != null, it.spell?.let { spell -> seen(spell).resolves[1] }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each condition, duration and failure of a save the rules do not play is told`() {
        // Given
        val rows = mapOf(
            "a damaging save held with concentration is told at the spell's duration" to ("level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] } }" to (listOf(NotPlayedYet("duration", "duration")) to null)),
            "a condition no one can shake a creature out of is told" to ("level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, condition: incapacitated, duration: { concentration: true, minutes: 1 }, repeatSave: true, endsOnDamage: true, secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 }, endsOnDamage: true } }] } }" to (listOf(NotPlayedYet("activation.resolution.onFail.0", "applyCondition")) to null)),
            "a condition that lasts minutes whatever its caster does is told at its duration" to ("level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, condition: incapacitated, duration: { minutes: 1 }, repeatSave: true, shake: true, endsOnDamage: true, secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 }, endsOnDamage: true } }] } }" to (listOf(NotPlayedYet("activation.resolution.onFail.0.duration", "duration")) to null)),
            "a second failure's condition that damage does not end is told" to ("level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, condition: incapacitated, duration: { concentration: true, minutes: 1 }, repeatSave: true, shake: true, endsOnDamage: true, secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 } } }] } }" to (listOf(NotPlayedYet("activation.resolution.onFail.0.secondFailure", "secondFailure")) to null)),
            "a save giving two conditions each worse on a second failure is told at its failure" to ("level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, condition: incapacitated, duration: { concentration: true, minutes: 1 }, repeatSave: true, shake: true, endsOnDamage: true, secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 }, endsOnDamage: true } }, { kind: applyCondition, condition: incapacitated, duration: { concentration: true, minutes: 1 }, repeatSave: true, shake: true, endsOnDamage: true, secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 }, endsOnDamage: true } }] } }" to (listOf(NotPlayedYet("activation.resolution.onFail", "onFail")) to null)),
            "a save that deals and gives nothing is told at its failure" to ("level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [] } }" to (listOf(NotPlayedYet("activation.resolution.onFail", "onFail")) to null)),
            "a condition of a spell not held with concentration is told at the spell's duration" to ("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, condition: incapacitated, duration: { concentration: true, minutes: 1 }, repeatSave: true, shake: true, endsOnDamage: true, secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 }, endsOnDamage: true } }] } }" to (listOf(NotPlayedYet("duration", "duration")) to null)),
            "concentration for part of a minute is told" to ("level: 1, duration: { concentration: true, minutes: 0.6 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, condition: incapacitated, duration: { concentration: true, minutes: 1 }, repeatSave: true, shake: true, endsOnDamage: true, secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 }, endsOnDamage: true } }] } }" to (listOf(NotPlayedYet("duration.minutes", "minutes")) to null)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aSpellWith(row.first).let { it.notPlayed.drop(2) to it.spell } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a condition held with concentration and worse on a second failure plays`() {
        // Given
        val expected = Spell.Resolution.Save.OnFail.Afflicts(
            listOf(Condition.Incapacitated), Condition.Unconscious, endsOnDamage = true, shaken = true,
        )

        // When
        val actual = aSpellWith("level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, condition: incapacitated, duration: { concentration: true, minutes: 1 }, repeatSave: true, shake: true, endsOnDamage: true, secondFailure: { condition: unconscious, duration: { concentration: true, minutes: 1 }, endsOnDamage: true } }] } }").spell?.let { seen(it).resolves[3] }

        // Then
        assertEquals(expected, actual)
    }
}
