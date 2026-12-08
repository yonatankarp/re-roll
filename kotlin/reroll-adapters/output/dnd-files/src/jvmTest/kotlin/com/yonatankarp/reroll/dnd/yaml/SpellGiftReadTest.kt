package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell landing without a roll plays as darts or as one gift to creatures of a side; any other mix of effects is told and the spell does not play.
class SpellGiftReadTest {
    @Test
    fun `darts at a foe strike as many and one more a slot`() {
        // Given
        val expected = listOf(Spell.Targets.Darts(2), Spell.Targets.Darts(3), Spell.Targets.Darts(4), Spell.Targets.Darts(5))

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addTargets: 1 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, projectiles: 2, resolution: { kind: automatic, damage: [{ amount: { dice: 1d4, bonus: { base: 1 } }, type: force }] } }").spell?.let { seen(it).resolves[2] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage dealt without darts is told at its darts`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.projectiles", "projectiles"), NotPlayedYet("upcast.perSlotLevel", "addTargets")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addTargets: 1 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: automatic, damage: [{ amount: { dice: 1d4, bonus: { base: 1 } }, type: force }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage dealt beside what effects give is told at its damage`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.damage", "damage"), NotPlayedYet("upcast.perSlotLevel", "addDice")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addDice: 2d8 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, damage: [{ amount: { dice: 1d4 }, type: force }], effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to rolls for minutes whatever its caster does are told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { minutes: 1 } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice and more added to rolls are told at their amount`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0.modifier.amount", "amount")) to null

        // When
        val actual = aSpellWith("level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4, bonus: { base: 1 } } }, duration: { concentration: true, minutes: 1 } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to rolls on a spell not held with concentration are told at the spell's duration`() {
        // Given
        val expected = listOf(NotPlayedYet("duration", "duration")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: saves, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing that grows by dice of another die is told at its upcast`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast", "upcast")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addDice: 1d6 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing that does not grow with a higher slot is told at its upcast`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast", "upcast")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing of a number alone is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { bonus: { base: 5 } } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing of dice and an ability's modifier is told at its amount`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0.amount", "amount"), NotPlayedYet("upcast.perSlotLevel", "addDice")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addDice: 2d8 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: abilityMod, ability: wis }] } } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing to the full is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0.full", "full")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: heal, amount: {}, full: true }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing in an area is told at its targeting`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting", "targeting"), NotPlayedYet("upcast.perSlotLevel", "addDice")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addDice: 2d8 } }, activation: { cost: [action, slot], targeting: { area: { shape: sphere, radius: 10 }, range: 60, side: enemy, choice: true }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armor class raised until another moment is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 2 } } }, duration: { until: yourNextTurnEnd } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base armor class of another ability is told at its formula`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0.modifier.formula", "formula")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: acFormula, formula: { base: 13, add: [{ kind: abilityMod, ability: int }] }, unarmored: true }, duration: { minutes: 480 } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base armor class below that of no armour is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: acFormula, formula: { base: 9, add: [{ kind: abilityMod, ability: dex }] }, unarmored: true }, duration: { minutes: 480 } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base armor class that armour does not end is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0.modifier", "acFormula")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: acFormula, formula: { base: 13, add: [{ kind: abilityMod, ability: dex }] } }, duration: { minutes: 480 } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raised hit point maximum healed by another number is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: maxHp, amount: { bonus: { base: 5 } } }, duration: { minutes: 480 } }, { kind: heal, amount: { bonus: { base: 4 } } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cure spending a pool is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0.pool", "pool")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: cure, conditions: [poisoned], pool: { resource: x, per: 1 } }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect of a kind the rules do not play is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0", "stabilize")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: stabilize }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.burst", "burst")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, burst: { radius: 5, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d6 }, type: fire }] }, effects: [{ kind: cure, conditions: [poisoned] }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ward on its caster alone strikes one of its side`() {
        // Given
        val expected = listOf("automatic", Spell.Side.Allies, listOf(Spell.Targets.Creatures(1), Spell.Targets.Creatures(1), Spell.Targets.Creatures(1), Spell.Targets.Creatures(1)))

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 5 } } }, duration: { until: yourNextTurnStart } }] } }").spell?.let { seen(it).resolves.take(3) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to rolls for minutes after one held with concentration are told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith(
            "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }, { kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { minutes: 1 } }] } }",
        ).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to rolls for minutes before one held with concentration are told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith(
            "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { minutes: 1 } }, { kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }] } }",
        ).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to rolls after a raised armor class are told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith(
            "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 2 } } }, duration: { concentration: true, minutes: 1 } }, { kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }] } }",
        ).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to rolls before a raised armor class are told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith(
            "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }, { kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 2 } } }, duration: { concentration: true, minutes: 1 } }] } }",
        ).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base armor class held with concentration is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith(
            "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: acFormula, formula: { base: 13, add: [{ kind: abilityMod, ability: dex }] }, unarmored: true }, duration: { concentration: true, minutes: 1 } }] } }",
        ).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to rolls for minutes between two held with concentration are told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith(
            "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }, { kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { minutes: 1 } }, { kind: modifier, modifier: { kind: bonus, to: saves, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }] } }",
        ).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raised armor class between two dice added to rolls is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aSpellWith(
            "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }, { kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 2 } } }, duration: { concentration: true, minutes: 1 } }, { kind: modifier, modifier: { kind: bonus, to: saves, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }] } }",
        ).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
