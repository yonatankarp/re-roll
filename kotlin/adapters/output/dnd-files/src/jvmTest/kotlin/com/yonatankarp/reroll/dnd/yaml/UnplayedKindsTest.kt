package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// An entry of a kind the rules do not play, or do not read yet, is kept by its id and told whole as not played.
class UnplayedKindsTest {
    @Test
    fun `a condition is told whole as not played yet`() {
        // Given
        val expected = listOf(NotPlayedYet("", "condition"))

        // When
        val actual = shipped<UnplayedEntry>("srd52:condition/blinded").notPlayed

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
    fun `an entry of a kind not read yet is told whole as not played yet`() {
        // Given
        val expected = listOf(NotPlayedYet("", "monster"))

        // When
        val actual = shipped<UnplayedEntry>("srd52:monster/goblin-warrior").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry of a kind not played keeps what it replaces and names nothing`() {
        // Given
        val expected = "srd52:condition/blinded" to emptyList<String>()

        // When
        val read = readOf<UnplayedEntry>(
            "conditions/c.yaml", "a:condition/x",
            "{ id: 'a:condition/x', replaces: 'srd52:condition/blinded', name: X, text: anything at all, source: Here }",
        )
        val actual = read.replaces.toString() to read.references.map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry of a kind not played still needs its id`() {
        // Given
        val expected = listOf("0.id: Invalid input: expected string, received undefined")

        // When
        val actual = toldOf("conditions/c.yaml", "{ name: X }")

        // Then
        assertEquals(expected, actual)
    }
}
