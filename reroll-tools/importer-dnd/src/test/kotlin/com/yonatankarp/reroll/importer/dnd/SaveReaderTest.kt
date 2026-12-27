package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// The general reader of a saving throw, newer or older.
class SaveReaderTest {
    private val entries = ReaderEntries("saves")

    @Test
    fun `an area or a count of creatures is read from the save's clause or its lead-in`() {
        // Given
        val names = listOf(
            "a cone of damage halved on a success",
            "a line with its width",
            "a cone or a line",
            "a cylinder read as a sphere",
            "everyone within reach",
            "two creatures",
            "a lead-in that moves and says where",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text that is no save or rolls first reads nothing`() {
        // Given
        val names = listOf(
            "a lead-in that rolls is no save",
            "no save at all",
            "older save with no failure",
            "nothing happens on a failure",
            "an unknown ability",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target's condition its size or its type limits whom the save aims at`() {
        // Given
        val names = listOf(
            "a target that must be prone",
            "a target grappled by it",
            "a target the monster is grappling",
            "a size limit on one creature",
            "a size limit in the lead",
            "only humanoids",
            "not constructs or undead",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a limit on whom the save aims at that cannot be read reads nothing`() {
        // Given
        val names = listOf("a gate that cannot be read", "a limit on who is no save")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage is read from the first sentence with the limits on the rest told`() {
        // Given
        val names = listOf(
            "an hp threshold that keeps the damage",
            "later damage noted",
            "damage to another creature",
            "an alternative damage left aside",
            "a flat damage and a minus bonus",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `conditions last as long as the failure says`() {
        // Given
        val names = listOf(
            "a condition that ends on damage",
            "waking on damage",
            "a condition until the monster's turn",
            "a condition until its own turn repeated",
            "a condition lasting as another",
            "a condition lasting as one it lacks",
            "a limited condition",
            "a swallow that ends the grapple",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `limits penalties and damage each turn read as modifiers`() {
        // Given
        val names = listOf(
            "ongoing damage read",
            "slowing limits",
            "a speed stopped for a minute",
            "disadvantage on an ability and a damage penalty",
            "no healing until the monster's turn",
            "disadvantage on the next attack",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a success that leaves an immunity reads as one`() {
        // Given
        val names = listOf(
            "immune after a success",
            "immune to all kin for an hour",
            "immune when the effect ends",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `later failures and either result read where they can be`() {
        // Given
        val names = listOf(
            "a second failure",
            "a later stage that cannot be tracked",
            "a curse on either result",
            "either result unread",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit point maximum drain reads where it takes all the damage`() {
        // Given
        val names = listOf("a drain", "a drain by one type of two", "a drain on either result")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older save is read in the newer shape`() {
        // Given
        val names = listOf("older save with a condition")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseSave)

        // Then
        assertEquals(expected, actual)
    }
}
