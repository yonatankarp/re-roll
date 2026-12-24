package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// What a manifest says is kept as written; what nothing reads yet is checked and let go.
class ManifestKeptTest {
    @Test
    fun `a manifest with no requirements requires nothing`() {
        // Given
        val expected = listOf("tome", "rules", "1.0.0", "^1", "d6@^1")

        // When
        val actual = keptOf(TOME)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `requirements are kept in the order written with a plugin named twice`() {
        // Given
        val manifest = TOME + "requires:\n  - { plugin: zeta, version: ^2 }\n  - { plugin: alpha, version: ^1.2 }\n" +
            "  - { plugin: zeta, version: ^2.1 }\n  - { plugin: beta, version: ^1 }\n"
        val expected = listOf("tome", "rules", "1.0.0", "^1", "d6@^1", "zeta ^2", "alpha ^1.2", "zeta ^2.1", "beta ^1")

        // When
        val actual = keptOf(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a requirement named again by an alias is kept each time`() {
        // Given
        val manifest = TOME + "requires: [&srd {plugin: srd, version: ^1}, *srd]\n"
        val expected = listOf("tome", "rules", "1.0.0", "^1", "d6@^1", "srd ^1", "srd ^1")

        // When
        val actual = keptOf(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an edition is accepted and not kept`() {
        // Given
        val manifests = listOf(
            TOME + "edition: \"\"\n",
            tomeWith("kind", "kind: adventure") + "edition: \"2024\"\n",
        )
        val expected = listOf(
            listOf("tome", "rules", "1.0.0", "^1", "d6@^1"),
            listOf("tome", "adventure", "1.0.0", "^1", "d6@^1"),
        )

        // When
        val actual = manifests.map(::keptOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attribution is kept as written for about`() {
        // Given
        val manifest = TOME + "attribution: >-\n  This tome draws on the Lantern Codex\n  by Imaginary Press.\n"
        val expected = "This tome draws on the Lantern Codex by Imaginary Press."

        // When
        val actual = attributionOf(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a manifest that writes no attribution asks for none`() {
        // Given
        val expected = null

        // When
        val actual = attributionOf(TOME)

        // Then
        assertEquals(expected, actual)
    }

    // An adventure names its licence as the rules do, in its attribution.
    @Test
    fun `an adventure's licence is kept as written in its attribution`() {
        // Given
        val manifest = tomeWith("kind", "kind: adventure") + "attribution: >-\n  Licensed under the\n  GPL-3.0-or-later.\n"
        val expected = "Licensed under the GPL-3.0-or-later."

        // When
        val actual = attributionOf(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that names no licence asks for no attribution`() {
        // Given
        val expected = null

        // When
        val actual = attributionOf(tomeWith("kind", "kind: adventure"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a precedence is kept as written in order with a plugin named twice`() {
        // Given
        val manifest = tomeWith("kind", "kind: adventure") + "precedence: [tome, srd, tome]\n"
        val expected = listOf("tome", "srd", "tome")

        // When
        val actual = precedenceOf(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin's precedence is kept for the run to tell, an empty one too`() {
        // Given
        val manifest = TOME + "precedence: []\n"
        val expected = emptyList<String>()

        // When
        val actual = precedenceOf(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a manifest that says nothing of precedence keeps none`() {
        // Given
        val manifest = tomeWith("kind", "kind: adventure")
        val expected = null

        // When
        val actual = precedenceOf(manifest)

        // Then
        assertEquals(expected, actual)
    }
}
