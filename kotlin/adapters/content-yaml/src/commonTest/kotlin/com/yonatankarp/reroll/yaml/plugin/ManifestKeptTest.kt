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
    fun `an edition an attribution and a precedence are accepted and not kept`() {
        // Given
        val manifests = listOf(
            TOME + "edition: \"\"\nattribution: Someone\nprecedence: [tome, srd, tome]\n",
            tomeWith("kind", "kind: adventure") + "precedence: [srd]\n",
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
}
