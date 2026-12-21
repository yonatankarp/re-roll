package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// When a reaction is taken, read from its Trigger.
class ReactionTriggersTest {
    @Test
    fun `a trigger on an attack names the attack and how far the reaction reaches`() {
        // Given
        val entries = listOf(
            "attacked",
            "self or seen creature hit",
            "self or ally hit",
            "wearer hit",
            "ally hit or failed",
            "seen creature hits",
            "hit from a fire creature",
        )
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trigger on a roll names the rolls it answers`() {
        // Given
        val entries = listOf(
            "own save failed",
            "own save or spell missed",
            "d20 test",
            "nearby roll",
            "studies or concentrates",
        )
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trigger on damage names the damage and who takes it`() {
        // Given
        val entries = listOf(
            "bloodied creature damaged",
            "damaged from nearby",
            "nearby creature deals damage",
            "typed damage",
            "any damage",
        )
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trigger on a creature moving or missing names where it is`() {
        // Given
        val entries = listOf("enemy enters", "ends its move", "starts its turn", "melee miss")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trigger it does not know reads nothing`() {
        // Given
        val entries = listOf("unknown trigger")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a response that answers only after a hit is taken once the hit lands`() {
        // Given
        val entries = listOf("melee hit", "ranged hit with damage", "hit by attack roll", "ally swap", "charmed swap")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resistance is taken before the damage lands`() {
        // Given
        val entries = listOf("melee damage")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a response to a hit on the bearer or an ally stays on the hit`() {
        // Given
        val entries = listOf("ally hit counterattack")
        val expected = ReactionEntries.expectedFor(entries)

        // When
        val actual = ReactionEntries.readAll(entries)

        // Then
        assertEquals(expected, actual)
    }
}
