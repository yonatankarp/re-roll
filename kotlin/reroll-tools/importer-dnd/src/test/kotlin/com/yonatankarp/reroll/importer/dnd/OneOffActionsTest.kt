package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// Actions and Bonus Actions one creature or a few have, read from their own wording.
class OneOffActionsTest {
    private val entries = OneOffEntries("actions")
    private val readers = Readers(entries.answers("action-saves.json"), entries.answers("action-attacks.json"))

    @Test
    fun `an action no fight needs reads as a note`() {
        // Given
        val names = listOf("no combat use by name", "carrying a willing friend")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move reads as a dash and a disengage or as bonus tactics`() {
        // Given
        val names = listOf(
            "a move as an action",
            "a move as an action underwater",
            "a move as an action with a recharge",
            "a half move as an action",
            "a half move as a bonus action with more after it",
            "a safe move as a bonus action underwater",
            "a dash as a bonus action",
            "a dash and a disengage",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack after hurting the bloodied is the known attack taken after an action`() {
        // Given
        val names = listOf(
            "an attack after hurting the bloodied",
            "an attack after hurting the bloodied that is no attack",
            "an ally urged to attack",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose failure kills reads with what it leaves out`() {
        // Given
        val names = listOf("a body stolen", "a life consumed")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points read with what comes with them`() {
        // Given
        val names = listOf(
            "temporary hit points with advantage and armour",
            "temporary hit points shared",
            "temporary hit points shared with no range",
            "temporary hit points with a nap",
            "temporary hit points with an edge on checks and saves",
            "temporary hit points given to others too",
            "temporary hit points on a save are no boon",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning invisible reads with how long it lasts`() {
        // Given
        val names = listOf(
            "invisible until its next turn",
            "invisible while it concentrates with a rider",
            "invisible until it ends it",
            "invisible but aimed at a target",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pulling and animating read as a forced move and an animation`() {
        // Given
        val names = listOf(
            "one held creature pulled",
            "each held creature pulled",
            "trees animated",
            "three trees animated",
            "a tattoo animated",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `effects on itself and round it read as zones senses and damage`() {
        // Given
        val names = listOf(
            "a deadly touch",
            "darkness round itself",
            "blindsight for a while",
            "damage to the poisoned round it",
            "damage to the cursed",
            "damage to the cursed with no curse",
            "a change of shape that heals",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save a trait or a form sets up is read by the save reader`() {
        // Given
        val names = listOf(
            "a breath of the chosen type",
            "a breath of a type no trait offers",
            "a form whose end frightens",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step into the ethereal plane is a teleport as far as it walks`() {
        // Given
        val names = listOf("a step into the ethereal plane", "a step into the ethereal plane with no speed")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that wounds adds the wound and a throw beyond its normal range`() {
        // Given
        val names = listOf("a dire wound", "a dire wound from a reach weapon")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `orders to allies read as boons and moves`() {
        // Given
        val names = listOf("a choice of boons for allies", "allies moved")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `curses marks and prisons read as their effects`() {
        // Given
        val names = listOf(
            "a corpse possessed",
            "a vulnerability to its own damage",
            "a vulnerability with no damage of its own",
            "a mark for hours",
            "an antimagic cone",
            "a prison",
            "a prison of no ability",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `holds and swallows read as conditions and lingering damage`() {
        // Given
        val names = listOf(
            "a strand",
            "swallowed from afar",
            "engulfed as it moves",
            "the bloodied possessed",
            "a whirlwind that pounds",
            "a whirlwind that only holds",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure rewritten for the save reader keeps its own effects`() {
        // Given
        val names = listOf("a stench", "a graft", "a drain on the held")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `uses taken in order are an action each with one use`() {
        // Given
        val names = listOf("uses in order", "uses in order with one unread")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll for one of several effects is a random action of its options`() {
        // Given
        val names = listOf("a rolled damage type", "a rolled damage type at hand", "rolled numbered options", "too few rolled options")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure of the monster's choice is an action for each option`() {
        // Given
        val names = listOf("a song of chosen effects", "serums of chosen effects", "unknown")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readActions(names, readers)

        // Then
        assertEquals(expected, actual)
    }
}
