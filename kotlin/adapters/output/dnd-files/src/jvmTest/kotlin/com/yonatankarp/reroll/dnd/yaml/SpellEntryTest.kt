package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell is read with its name, level and classes, and every piece of it not played is told at its place.
class SpellEntryTest {
    @Test
    fun `a spell keeps its name and its level`() {
        // Given
        val expected = "Magic Missile" to 1

        // When
        val actual = shipped<SpellEntry>("srd52:spell/magic-missile").let { it.name to it.level.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the classes that learn a spell are what it names`() {
        // Given
        val expected = listOf("srd52:class/sorcerer", "srd52:class/wizard")

        // When
        val actual = shipped<SpellEntry>("srd52:spell/magic-missile").references.map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell keeps what it replaces`() {
        // Given
        val expected = "srd52:spell/fire-bolt"

        // When
        val actual = aSpellWith("replaces: 'srd52:spell/fire-bolt', level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").replaces.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell that plays is told only by its school and its components`() {
        // Given
        val expected = listOf(NotPlayedYet("school", "evocation"), NotPlayedYet("components", "components"))

        // When
        val actual = shipped<SpellEntry>("srd52:spell/fire-bolt").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ritual is told and the spell still plays`() {
        // Given
        val expected = listOf(NotPlayedYet("school", "evocation"), NotPlayedYet("ritual", "ritual"), NotPlayedYet("components", "components")) to true

        // When
        val actual = aSpellWith("ritual: true, level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell not cast as a ritual tells nothing of it`() {
        // Given
        val expected = listOf(NotPlayedYet("school", "evocation"), NotPlayedYet("components", "components"))

        // When
        val actual = aSpellWith("ritual: false, level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell with no activation is told whole and plays no spell`() {
        // Given
        val expected = listOf(NotPlayedYet("", "spell")) to null

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell of no use in a fight is told why and plays no spell`() {
        // Given
        val expected = listOf(NotPlayedYet("outOfCombat", "utility")) to null

        // When
        val actual = aSpellWith("outOfCombat: utility, level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast over several turns is told and plays no spell`() {
        // Given
        val expected = listOf(NotPlayedYet("castRounds", "castRounds")) to null

        // When
        val actual = aSpellWith("castRounds: 10, level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action a spell gives while it lasts is told and the spell still plays`() {
        // Given
        val expected = listOf(NotPlayedYet("lasting", "lasting")) to true

        // When
        val actual = aSpellWith("lasting: { cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic } }, level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a spell does between fights is told and the spell still plays`() {
        // Given
        val expected = listOf(NotPlayedYet("scene", "scene")) to true

        // When
        val actual = aSpellWith("scene: { cost: [action], targeting: { self: true }, resolution: { kind: automatic } }, level: 0, duration: instantaneous, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } }").let { it.notPlayed.drop(2) to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell with the ritual tag is read so, and casting it as a ritual is told`() {
        // Given
        val expected = true to listOf(NotPlayedYet("ritual", "ritual"))

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous, ritual: true").let { it.ritual to it.notPlayed.filter { told -> told.at == "ritual" } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell without the ritual tag is read so`() {
        // Given
        val expected = false

        // When
        val actual = aSpellWith("level: 1, duration: instantaneous").ritual

        // Then
        assertEquals(expected, actual)
    }
}
