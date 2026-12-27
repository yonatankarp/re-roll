package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// The Dungeon Master's entries the rules do not read, a glossary's and those of a story's options, are held to their
// shape.
class UnreadEntriesTest {
    @Test
    fun `a bastion entry that is neither a facility nor an event is refused`() {
        // Given
        val expected = listOf("type: must be one of \"facility\", \"event\"")

        // When
        val actual = flawsOf("bastions", "{ id: 'a:bastion/forge', name: Forge, type: fort, text: It forges. }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trap that lists none of its DCs is refused`() {
        // Given
        val expected = listOf("dcs: missing, expected a list")

        // When
        val actual = flawsOf("traps", "{ id: 'a:trap/pit', name: Pit, severity: nuisance, text: A pit. }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hazard's band of levels has a severity of the new rules alone`() {
        // Given
        val expected = listOf("levels.0.severity: must be one of \"nuisance\", \"deadly\"")

        // When
        val actual = flawsOf("hazards", "{ id: 'a:hazard/ice', name: Ice, levels: [{ min: 1, max: 4, severity: setback }], dcs: [10], text: Thin ice. }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trap's scaling row gives every column as text`() {
        // Given
        val expected = listOf("scaling.0.values.Damage: expected text, found a number")

        // When
        val actual = flawsOf(
            "traps",
            "{ id: 'a:trap/pit', name: Pit, scaling: [{ levels: { min: 1, max: 4 }, dc: 12, values: { Damage: 7 } }], dcs: [12], text: A pit. }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poison costs no less than nothing`() {
        // Given
        val expected = listOf("costGp: must be at least 0")

        // When
        val actual = flawsOf("poisons", "{ id: 'a:poison/sting', name: Sting, costGp: -1, delivery: injury, text: It stings. }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a puzzle's hint names a skill there is`() {
        // Given
        val expected = listOf("hints.0.skills.0: must be one of ${Words.skills.keys.joinToString(", ") { "\"$it\"" }}")

        // When
        val actual = flawsOf(
            "puzzles",
            "{ id: 'a:puzzle/door', name: Door, text: A door., solution: Knock., hints: [{ ability: int, skills: [lockpicking], dc: 10, text: Look. }] }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sidekick class's level gives a Proficiency Bonus of 2 or more`() {
        // Given
        val expected = listOf("levels.0.proficiencyBonus: must be at least 2")

        // When
        val actual = flawsOf("sidekick-classes", "{ id: 'a:sidekick-class/guard', name: Guard, text: A guard., levels: [{ level: 1, proficiencyBonus: 1 }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules term may have empty text and nothing but a glossary's keys`() {
        // Given
        val expected = listOf("unknown key \"members\"")

        // When
        val actual = flawsOf("rule-terms", "{ id: 'a:rule-term/bloodied', name: Bloodied, source: A Book, text: '', members: [] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster family lists its members by their ids`() {
        // Given
        val expected = listOf("members.0: must look like plugin:kind/name")

        // When
        val actual = flawsOf("monster-families", "{ id: 'a:monster-family/goblins', name: Goblins, source: A Book, text: Goblins., members: [Goblin] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair lists its owners and no members`() {
        // Given
        val expected = listOf("unknown key \"members\"")

        // When
        val actual = flawsOf("lairs", "{ id: 'a:lair/den', name: Den, source: A Book, text: A den., owners: ['a:monster/wolf'], members: ['a:monster/wolf'] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an epic destiny is held to a supernatural gift's shape`() {
        // Given
        val expected = listOf("automation: must be one of \"full\", \"partial\", \"text\"")

        // When
        val actual = flawsOf("epic-destinies", "{ id: 'a:epic-destiny/doom', name: Doom, source: A Book, text: Doom., automation: some }")

        // Then
        assertEquals(expected, actual)
    }
}
