package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's species, their traits, its backgrounds and its feats read from its saved page.
class OriginsTest {
    @Test
    fun `a species with a choice of size stores the first and keeps the printed line in its text`() {
        // Given
        val slugs = listOf("cinderfolk")
        val expected = OriginsPage.expected("species", slugs)

        // When
        val actual = OriginsPage.actual("species", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `species under one heading share its introduction and each reads its own traits`() {
        // Given
        val slugs = listOf("smoke-ashborn", "flame-ashborn")
        val expected = OriginsPage.expected("species", slugs)

        // When
        val actual = OriginsPage.actual("species", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older book's labelled traits and plain bold labels name a species' fields and traits`() {
        // Given
        val slugs = listOf("old-ones", "plain-kin")
        val expected = OriginsPage.expected("species", slugs)

        // When
        val actual = OriginsPage.actual("species", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species introduced in another's section takes its traits from a heading under one that is no species`() {
        // Given
        val slugs = listOf("clockgnome")
        val expected = OriginsPage.expected("species", slugs)

        // When
        val actual = OriginsPage.actual("species", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trait whose whole text is a resistance or a hit point increase plays and any other is text`() {
        // Given
        val slugs = listOf(
            "cinderfolk-ember-skin",
            "cinderfolk-hearth-bond",
            "cinderfolk-kiln-hardy",
            "cinderfolk-glow",
        )
        val expected = OriginsPage.expected("species-traits", slugs)

        // When
        val actual = OriginsPage.actual("species-traits", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `traits printed in each book's way are each read`() {
        // Given
        val slugs = listOf(
            "smoke-ashborn-drift",
            "flame-ashborn-flare",
            "old-ones-stone-endurance",
            "plain-kin-keen-nose",
            "plain-kin-quick-hands",
            "clockgnome-gears",
        )
        val expected = OriginsPage.expected("species-traits", slugs)

        // When
        val actual = OriginsPage.actual("species-traits", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background's feat is a known one where the content holds it and the book's own otherwise`() {
        // Given
        val slugs = listOf("smith", "guard", "sage")
        val expected = OriginsPage.expected("backgrounds", slugs)

        // When
        val actual = OriginsPage.actual("backgrounds", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat with an option or any of a kind holds one and notes the rest`() {
        // Given
        val slugs = listOf("tinker", "haunted")
        val expected = OriginsPage.expected("backgrounds", slugs)

        // When
        val actual = OriginsPage.actual("backgrounds", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat's category comes from the line under its name and its ability increase from its text`() {
        // Given
        val slugs = listOf(
            "ember-adept",
            "hearty",
            "steady",
            "blade-dance",
            "boon-of-ash",
            "shadow-touched",
            "mark-of-flame",
            "bold-strike",
        )
        val expected = OriginsPage.expected("feats", slugs)

        // When
        val actual = OriginsPage.actual("feats", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older book's chapter of feats with no line saying what each is is general and its racial feats racial`() {
        // Given
        val slugs = listOf("eager", "wary", "cinder-heart")
        val expected = OriginsPage.expected("feats", slugs)

        // When
        val actual = OriginsPage.actual("feats", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each feat grants a feature of its text`() {
        // Given
        val slugs = listOf(
            "feat-ember-adept",
            "feat-hearty",
            "feat-steady",
            "feat-blade-dance",
            "feat-boon-of-ash",
            "feat-shadow-touched",
            "feat-mark-of-flame",
            "feat-bold-strike",
            "feat-eager",
            "feat-wary",
            "feat-cinder-heart",
        )
        val expected = OriginsPage.expected("feat-features", slugs)

        // When
        val actual = OriginsPage.actual("feat-features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading of traits with no species or no creature type is no species`() {
        // Given
        val expected = OriginsPage.expectedSlugs("species")

        // When
        val actual = OriginsPage.slugs("species")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading with no line saying it is a feat is no feat`() {
        // Given
        val expected = OriginsPage.expectedSlugs("feats")

        // When
        val actual = OriginsPage.slugs("feats")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each entry prints into its draft as the oracle's does, a value placed twice referred back to`() {
        // Given
        val parsers = listOf("species", "species-traits", "backgrounds", "feats", "feat-features")
        val expected = parsers.map(OriginsPage::expectedYaml)

        // When
        val actual = parsers.map(OriginsPage::yaml)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat raises the abilities its increase names or any of them`() {
        // Given
        val texts = listOf("Ability Score Increase. Increase your Dexterity or Charisma score by 1.", "Ability Score Increase. Increase one ability score of your choice by 1.", "No increase here.")
        val expected = listOf(listOf("dex", "cha"), listOf("str", "dex", "con", "int", "wis", "cha"), null)

        // When
        val actual = texts.map(::abilityIncreaseOf)

        // Then
        assertEquals(expected, actual)
    }
}
