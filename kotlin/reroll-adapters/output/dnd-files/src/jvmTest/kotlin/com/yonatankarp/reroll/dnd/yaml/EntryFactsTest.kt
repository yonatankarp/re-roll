package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// What a sheet and a pick card tell of an entry beside its text, as its file writes it: a spell's school, casting time
// and range, a species' size, an item's weight, how much of a feature the rules play, a feat's own text and whether it
// asks for choices or raises scores the rules leave to the player; and nothing of any of these for an entry of another
// kind.
class EntryFactsTest {
    @Test
    fun `a spell has the school casting time and range its file writes`() {
        // Given
        val spell: DndEntry = shipped<SpellEntry>("srd52:spell/bless")
        val expected = listOf("enchantment", "Action", "30 feet")

        // When
        val actual = spell.asSpell?.let { listOf(it.school, it.castingTime, it.range) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry other than a spell is no spell`() {
        // Given
        val feature: DndEntry = shipped<FeatureEntry>("srd52:feature/second-wind")
        val expected: SpellEntry? = null

        // When
        val actual = feature.asSpell

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species has the size its file writes`() {
        // Given
        val species: DndEntry = shipped<SpeciesEntry>("srd52:species/elf")
        val expected = "medium"

        // When
        val actual = species.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item has the weight in pounds its file writes`() {
        // Given
        val dagger: DndEntry = shipped<EquipmentEntry>("srd52:item/dagger")
        val expected = 1.0

        // When
        val actual = dagger.weight

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature the rules play whole is played in full`() {
        // Given
        val feature: DndEntry = shipped<FeatureEntry>("srd52:feature/second-wind")
        val expected = FeatureEntry.Automation.Full

        // When
        val actual = feature.automation

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature the rules play in part is played partly`() {
        // Given
        val feature: DndEntry = shipped<FeatureEntry>("srd52:feature/improved-blessed-strikes")
        val expected = FeatureEntry.Automation.Partial

        // When
        val actual = feature.automation

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat says what its file prints of it`() {
        // Given
        val feat: DndEntry = shipped<FeatEntry>("srd52:feat/archery")
        val expected = "You gain a +2 bonus to attack rolls with Ranged weapons."

        // When
        val actual = feat.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat that only grants features has no rules of its own`() {
        // Given
        val feat = shipped<FeatEntry>("srd52:feat/archery")
        val expected = false

        // When
        val actual = feat.ownRules

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat that asks for choices has rules of its own`() {
        // Given
        val feat = shipped<FeatEntry>("srd52:feat/skilled")
        val expected = true

        // When
        val actual = feat.ownRules

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat that raises a score has rules of its own`() {
        // Given
        val feat = shipped<FeatEntry>("srd52:feat/grappler")
        val expected = true

        // When
        val actual = feat.ownRules

        // Then
        assertEquals(expected, actual)
    }
}
