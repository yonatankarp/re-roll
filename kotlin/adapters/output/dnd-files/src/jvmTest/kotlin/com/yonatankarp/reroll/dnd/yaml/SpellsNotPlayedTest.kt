package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped spell that does nothing the rules play in a fight is read with no spell, and what it does is told.
class SpellsNotPlayedTest {
    @Test
    fun `guidance's bonus to checks is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0.modifier.to", "checks"), NotPlayedYet("activation.resolution.effects.0.pick", "pick")) to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/guidance").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `light's zone is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0", "zone")) to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/light").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spare the dying's stabilising is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0", "stabilize")) to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/spare-the-dying").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fireball's area that catches every side and its half damage on a success are told`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activation.targeting", "area"),
            NotPlayedYet("activation.resolution.onSuccessDamage", "half"),
            NotPlayedYet("upcast.perSlotLevel", "addDice"),
        ) to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/fireball").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `counterspell's trigger and what it does are told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.trigger.spellCast", "spellCast"), NotPlayedYet("activation.resolution.onFail.0", "counter")) to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/counterspell").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell that takes longer than a turn to cast is told why`() {
        // Given
        val expected = NotPlayedYet("outOfCombat", "castingTime") to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/resurrection").let { it.notPlayed.last() to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
