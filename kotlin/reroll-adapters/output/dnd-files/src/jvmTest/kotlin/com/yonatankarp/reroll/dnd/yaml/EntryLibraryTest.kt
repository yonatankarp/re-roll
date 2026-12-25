package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

/** A spell the adventure a writes, naming the library headings [library] when there are any. */
private fun aSpell(library: String?) =
    "{ id: 'a:spell/x', name: X, school: evocation, classes: ['srd52:class/wizard'], castingTime: Action, range: 60 feet, " +
        "components: 'V', text: T, automation: full, level: 0, duration: instantaneous, " +
        (library?.let { "library: $it, " } ?: "") +
        "activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, " +
        "resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] } } }"

// An entry keeps the library headings it describes as its file writes them, so the game can open the book where the
// entry is printed: an entry the rules play, as a spell, and one they keep only by its id, as a condition.
class EntryLibraryTest {
    @Test
    fun `a spell keeps the headings it names in the order its file writes them`() {
        // Given
        val expected = listOf("b/0007-spells#x", "b/0002-casting")

        // When
        val actual = readOf<SpellEntry>("spells/s.yaml", "a:spell/x", aSpell("['b/0007-spells#x', 'b/0002-casting']")).library

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell that names no heading keeps none`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = readOf<SpellEntry>("spells/s.yaml", "a:spell/x", aSpell(null)).library

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition the rules keep only by its id keeps the heading it names`() {
        // Given
        val expected = listOf("b/0040-dazed")

        // When
        val actual = readOf<UnplayedEntry>(
            "conditions/c.yaml", "a:condition/dazed",
            "{ id: 'a:condition/dazed', name: Dazed, source: Here, text: Dazed., library: ['b/0040-dazed'] }",
        ).library

        // Then
        assertEquals(expected, actual)
    }
}
