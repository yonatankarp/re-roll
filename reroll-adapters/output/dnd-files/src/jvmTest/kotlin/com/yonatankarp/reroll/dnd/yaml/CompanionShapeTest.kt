package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// A companion, which the rules do not play yet, is held to its shape, how a spell would play it among it.
class CompanionShapeTest {
    @Test
    fun `a companion with a spell's level and its numbers to play is whole`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOf("companions/c.yaml", aCompanion("play: { level: 3, ac: 13, hp: 30, speed: 30 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion summoned past a spell's 9th level is refused`() {
        // Given
        val expected = listOf("0.play.level: must be at most 9")

        // When
        val actual = toldOf("companions/c.yaml", aCompanion("play: { level: 10, ac: 13, hp: 30, speed: 30 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's forms are two or more`() {
        // Given
        val expected = listOf("0.play.forms: must list at least 2 items")

        // When
        val actual = toldOf("companions/c.yaml", aCompanion("play: { level: 3, ac: 13, hp: 30, speed: 30, forms: [{ name: Ghostly }] }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's action says what it does`() {
        // Given
        val expected = listOf("0.play.actions.0.activation: missing, expected a map")

        // When
        val actual = toldOf("companions/c.yaml", aCompanion("play: { level: 3, ac: 13, hp: 30, speed: 30, actions: [{ name: Claw }] }"))

        // Then
        assertEquals(expected, actual)
    }

    // A companion whose stat block is printed with formulas, with [keys] written after it.
    private fun aCompanion(keys: String) =
        "{ id: 'a:companion/spirit', name: Spirit, ac: 11 + the spell's level, hp: '30', speed: 30 ft., " +
            "abilities: { str: 10, dex: 10, con: 10, int: 10, wis: 10, cha: 10 }, text: A spirit., $keys }"
}
