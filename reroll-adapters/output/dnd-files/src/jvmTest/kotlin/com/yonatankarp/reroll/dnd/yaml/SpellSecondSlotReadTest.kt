package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A second slot a spell's cast spends besides its own, as Contingency spends the slot of the spell it stores: a cost part
// with its least level (`{ slot: 4 }`) beside the spell's own slot. Where it cannot be paid with the spell's own slot on
// the caster's turn, it is told and the spell does not play.

/** A ward like Mage Armor's on one ally at a touch, lasting eight hours. */
private const val A_WARD = "targeting: { creatures: 1, range: touch, side: ally }, resolution: { kind: automatic, damage: [], " +
    "effects: [{ kind: modifier, modifier: { kind: acFormula, formula: { base: 13, add: [{ kind: abilityMod, ability: dex }] }, " +
    "unarmored: true }, duration: { minutes: 480 } }] }"

/** A level 1 spell lasting no time, its activation costing [cost] and casting [A_WARD]. */
private fun aWardCosting(cost: String): SpellEntry = aSpellCast("cost: $cost, $A_WARD")

class SpellSecondSlotReadTest {
    @Test
    fun `a second slot of level 4 beside the spells own is read with its level`() {
        // Given
        val expected = Spell.Level.of(4)

        // When
        val actual = aWardCosting("[action, slot, { slot: 4 }]").spell?.alsoSpends

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell spending its own slot alone spends no second`() {
        // Given
        val expected = null

        // When
        val actual = aWardCosting("[action, slot]").spell?.alsoSpends

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second slot without the spells own is told and the spell does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.cost", "secondSlot")) to null

        // When
        val actual = aWardCosting("[action, { slot: 4 }]").let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two second slots are told and the spell does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.cost", "secondSlot")) to null

        // When
        val actual = aWardCosting("[action, slot, { slot: 4 }, { slot: 2 }]").let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second slot written with gold beside it tells the gold and the spell does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.cost.2.gold", "gold")) to null

        // When
        val actual = aWardCosting("[action, slot, { slot: 4, gold: 100 }]").let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second slot of level 0 is refused, as no slot is a cantrip's`() {
        // Given
        val expected = listOf("0.activation.cost.2.slot: must be at least 1")

        // When
        val actual = toldOfASpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot, { slot: 0 }], $A_WARD }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second slot above level 9 is refused`() {
        // Given
        val expected = listOf("0.activation.cost.2.slot: must be at most 9")

        // When
        val actual = toldOfASpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot, { slot: 10 }], $A_WARD }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ritual spending a second slot is told at its ritual tag and does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("ritual", "secondSlot")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, ritual: true, activation: { cost: [action, slot, { slot: 1 }], $A_WARD }")
            .let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack spending a second slot is told at its cost and does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.cost", "secondSlot")) to null

        // When
        val actual = aSpellCast("cost: [action, slot, { slot: 1 }], $ONE_FOE, $A_SPELL_ATTACK").let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction spending a second slot is told at its cost and does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.cost", "secondSlot")) to null

        // When
        val actual = aSpellCast(
            "cost: [reaction, slot, { slot: 1 }], trigger: { hitByAttack: true }, targeting: { self: true }, resolution: { kind: automatic, " +
                "effects: [{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 5 } } }, duration: { until: yourNextTurnStart } }] }",
        ).let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
