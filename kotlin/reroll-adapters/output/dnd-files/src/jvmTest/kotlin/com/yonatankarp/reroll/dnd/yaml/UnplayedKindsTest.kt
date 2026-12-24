package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An entry of a kind the rules do not play is held to its shape, kept by its id and told whole as not played, unless
// the rules build it in.
class UnplayedKindsTest {
    @Test
    fun `a condition the rules build in is read without a word`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = shipped<UnplayedEntry>("srd52:condition/blinded").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `exhaustion is a condition the rules build in`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = shipped<UnplayedEntry>("srd52:condition/exhaustion").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition the rules do not build in is told whole as not played yet`() {
        // Given
        val expected = listOf(NotPlayedYet("", "condition"))

        // When
        val actual = readOf<UnplayedEntry>("conditions/c.yaml", "a:condition/dazed", "{ id: 'a:condition/dazed', name: Dazed, source: Here, text: Dazed. }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition keeps what it replaces and names nothing`() {
        // Given
        val expected = "srd52:condition/blinded" to emptyList<String>()

        // When
        val read = readOf<UnplayedEntry>(
            "conditions/c.yaml", "a:condition/blinded",
            "{ id: 'a:condition/blinded', replaces: 'srd52:condition/blinded', name: X, text: anything at all, source: Here }",
        )
        val actual = read.replaces.toString() to read.references.map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition still needs its id`() {
        // Given
        val expected = listOf("0.id: missing, expected text")

        // When
        val actual = toldOf("conditions/c.yaml", "{ name: X, source: Here, text: X. }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion is told whole as not played yet`() {
        // Given
        val expected = listOf(NotPlayedYet("", "companion"))

        // When
        val actual = shipped<UnplayedEntry>("srd52:companion/draconic-spirit").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry of a kind not played keeps what it replaces and names nothing`() {
        // Given
        val expected = "srd52:companion/draconic-spirit" to emptyList<String>()

        // When
        val read = readOf<UnplayedEntry>(
            "companions/c.yaml", "a:companion/x",
            "{ id: 'a:companion/x', replaces: 'srd52:companion/draconic-spirit', name: X, ac: '12', hp: '10', speed: 30 ft., abilities: { str: 10, dex: 10, con: 10, int: 10, wis: 10, cha: 10 }, text: anything at all }",
        )
        val actual = read.replaces.toString() to read.references.map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry of a kind not played still needs its id`() {
        // Given
        val expected = listOf("0.id: missing, expected text")

        // When
        val actual = toldOf(
            "companions/c.yaml",
            "{ name: X, ac: '12', hp: '10', speed: 30 ft., abilities: { str: 10, dex: 10, con: 10, int: 10, wis: 10, cha: 10 }, text: anything at all }",
        )

        // Then
        assertEquals(expected, actual)
    }
}
