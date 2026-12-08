package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a higher slot or a cantrip's tier adds plays where the spell takes it; any other step is told and left off, and the spell plays without it.
class SpellStepsTest {
    @Test
    fun `targets added to a spell attack a slot are told and the spell plays without them`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel", "addTargets")) to true

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addTargets: 1 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to a save's damage a slot are told and the spell plays without them`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel", "addDice")) to true

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addDice: 1d8 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] } }").let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added to darts a slot are told and the spell plays without them`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel", "addDice")) to true

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addDice: 1d4 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, projectiles: 3, resolution: { kind: automatic, damage: [{ amount: { dice: 1d4 }, type: force }] } }").let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an upcast of a cantrip is told and the cantrip plays without it`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel", "addDice")) to true

        // When
        val actual = aSpellWith("level: 0, duration: instantaneous, upcast: { perSlotLevel: { addDice: 1d10 } }, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a levelled spell's growth as a cantrip is told and the spell plays without it`() {
        // Given
        val expected = listOf(NotPlayedYet("cantrip.perTier", "addDice")) to true

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, cantrip: { perTier: { addDice: 1d10 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added only every so many slots are told and the spell plays without them`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel.every", "every")) to false

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addDice: 1d10, every: 2 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed.drop(2) to it.spell?.upcasts }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus added a slot is told and the spell plays without it`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel.addBonus", "addBonus")) to true

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, upcast: { perSlotLevel: { addBonus: 5 } }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip's targets added a tier are told and the cantrip plays without them`() {
        // Given
        val expected = listOf(NotPlayedYet("cantrip.perTier", "addTargets")) to true

        // When
        val actual = aSpellWith("level: 0, duration: instantaneous, cantrip: { perTier: { addTargets: 1 } }, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures added a slot to a spell giving dice to rolls strike more`() {
        // Given
        val expected = listOf(Spell.Targets.Creatures(3), Spell.Targets.Creatures(4), Spell.Targets.Creatures(5), Spell.Targets.Creatures(6))

        // When
        val actual = aSpellWith("level: 1, duration: { concentration: true, minutes: 1 }, upcast: { perSlotLevel: { addTargets: 1 } }, activation: { cost: [action, slot], targeting: { creatures: 3, range: 30, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }] } }").spell?.let { seen(it).resolves[2] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell that does not play tells its upcast too`() {
        // Given
        val expected = NotPlayedYet("upcast.perSlotLevel", "addDice")

        // When
        val actual = shipped<SpellEntry>("srd52:spell/fireball").notPlayed.last()

        // Then
        assertEquals(expected, actual)
    }
}
