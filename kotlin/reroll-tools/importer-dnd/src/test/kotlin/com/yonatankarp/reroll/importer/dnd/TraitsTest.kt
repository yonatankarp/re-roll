package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's traits read as areas round it or as passives the game plays.
class TraitsTest {
    @Test
    fun `light and shadow read as their sensitivity and resistance`() {
        // Given
        val names = listOf("sunlight sensitivity", "bright light with a burn", "living shadow")
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trait the game plays by its label reads as that passive`() {
        // Given
        val names = listOf(
            "greater magic resistance",
            "immutable form",
            "fey ancestry",
            "lucky",
            "displacement",
            "web walker",
            "jumper",
            "undead fortitude",
        )
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage and evasion read with when they hold`() {
        // Given
        val names = listOf(
            "flyby",
            "evasion of any save",
            "evasion of dexterity saves",
            "blood frenzy",
            "bloodied fury",
            "advantage while bloodied",
            "frightened prey",
        )
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage it takes or deals back reads as absorption flinching or retaliation`() {
        // Given
        val names = listOf("absorption", "flinches", "corrosive", "adhesive", "stone restoration")
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ward reads with what suppresses it`() {
        // Given
        val names = listOf(
            "ward while not attacking",
            "ward while not incapacitated",
            "reactive",
            "invisible",
        )
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moving through creatures walls or gaps reads as one passive`() {
        // Given
        val names = listOf("swarm", "incorporeal", "earth glide", "tunneler", "forest walker")
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a leap reads with its run-up`() {
        // Given
        val names = listOf("standing leap", "running leap")
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `regeneration reads with what stops it`() {
        // Given
        val names = listOf("regeneration", "older regeneration", "no regeneration")
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `light and auras of advantage read as auras round it`() {
        // Given
        val names = listOf("light", "no healing", "inspiring presence", "undead presence", "own presence")
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aura that harms slows or heals reads with when it acts`() {
        // Given
        val names = listOf("heat aura", "dread aura", "difficult ground with damage", "bolster inventions")
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst where it dies reads only with an area`() {
        // Given
        val names = listOf("death burst", "death burst with no area")
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the one-of-a-kind auras read as their passives`() {
        // Given
        val names = listOf(
            "bravery",
            "words of reason",
            "haunted zone",
            "explosive core",
            "violence",
            "fog bound",
        )
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save for those in an aura reads with the turn it catches them on`() {
        // Given
        val names = listOf(
            "stench",
            "terrifying aura on enemies at turn end",
            "culling aura on the bloodied",
            "possessive aura",
            "aura that cannot be read",
            "nothing known",
        )
        val expected = TraitEntries.expectedFor(names)

        // When
        val actual = TraitEntries.readAll(names)

        // Then
        assertEquals(expected, actual)
    }
}
