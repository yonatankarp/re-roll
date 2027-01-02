package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a spell strikes only creatures its caster can see, read from its targeting's `seen`: chosen creatures, or the
// foes of the caster's choice in a sphere, as a spell aimed at "a creature you can see" or those "you can see" in an
// area. Unwritten, it is false.

private const val A_SAVE = "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, " +
    "damage: [{ amount: { dice: 1d8 }, type: radiant }] }"

/** A level 1 spell lasting no time, saved against, aimed as [targeting] says. */
private fun aSpellAimed(targeting: String): SpellEntry =
    aSpellWith("level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { $targeting }, $A_SAVE }")

class SeenTargetsReadTest {
    @Test
    fun `a spell strikes only creatures its caster sees where its targeting says seen`() {
        // Given
        val rows = mapOf(
            "a foe it sees" to ("creatures: 1, range: 60, side: enemy, seen: true" to true),
            "a foe, seen said false" to ("creatures: 1, range: 60, side: enemy, seen: false" to false),
            "a foe, seen unwritten" to ("creatures: 1, range: 60, side: enemy" to false),
            "the foes it sees in a sphere of its choice" to ("area: { shape: sphere, radius: 10 }, range: 60, side: enemy, choice: true, seen: true" to true),
            "the foes in a sphere of its choice, seen unwritten" to ("area: { shape: sphere, radius: 10 }, range: 60, side: enemy, choice: true" to false),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.mapValues { (_, row) -> aSpellAimed(row.first).spell?.seen }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an emanation or a cone from its caster, of the caster's choice, is told alike whether or not it is seen`() {
        // Given
        val emanation = "area: { shape: emanation, radius: 30 }, range: self, side: enemy, choice: true"
        val cone = "area: { shape: cone, radius: 60 }, range: self, side: enemy, choice: true"
        val rows = mapOf(
            "the foes it sees in an emanation" to ("$emanation, seen: true" to emanation),
            "the foes in an emanation, seen said false" to ("$emanation, seen: false" to emanation),
            "the foes it sees in a cone" to ("$cone, seen: true" to cone),
            "the foes in a cone, seen unwritten" to (cone to cone),
        )
        val expected = rows.mapValues { (_, row) -> aSpellAimed(row.second).let { it.spell to it.notPlayed } }

        // When
        val actual = rows.mapValues { (_, row) -> aSpellAimed(row.first).let { it.spell to it.notPlayed } }

        // Then
        assertEquals(expected, actual)
    }
}
