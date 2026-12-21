package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// A manifest, and each requirement in it, has a fixed set of keys: any other is refused, after what is wrong with the
// keys it should have.
class ManifestKeysTest {
    @Test
    fun `a key no manifest has is refused`() {
        // Given
        val expected = mapOf(
            TOME + "extra: 1\n" to listOf("unknown key \"extra\""),
            TOME + "zeta: 1\nalpha: 2\n" to listOf("unknown keys \"zeta\", \"alpha\""),
            TOME + "requires:\n  - { plugin: tome, version: ^1, why: x }\n" to
                listOf("requires.0: unknown key \"why\""),
            "<<: {id: tome}\n" + tomeWithout("id") to
                listOf("id: missing, expected text", "unknown key \"<<\""),
        )

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a requirement with neither key is told of both`() {
        // Given
        val manifest = TOME + "requires:\n  - {}\n"
        val expected = listOf(
            "requires.0.plugin: missing, expected text",
            "requires.0.version: missing, expected text",
        )

        // When
        val actual = flawsOf(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every flaw is told in the order the keys are checked`() {
        // Given
        val manifest = "id: Tome\nkind: rules\nversion: x\nsdk: y\nsystem: z\ndistribution: q\nextra: 1\nrequires:\n" +
            "  - b\n  - { plugin: B, version: 1.0.0, x: 1 }\nedition: 5\nprecedence: [Q]\n"
        val expected = listOf(
            "id: must be lowercase letters, digits, dots and dashes, starting with a letter or digit",
            "version: must be x.y.z",
            "sdk: must be a caret range such as ^1",
            "requires.0: expected a map, found text",
            "requires.1.plugin: must be lowercase letters, digits, dots and dashes, starting with a letter or digit",
            "requires.1.version: must be a caret range such as ^1",
            "requires.1: unknown key \"x\"",
            "distribution: must be one of \"shipped\", \"private\"",
            "edition: expected text, found a number",
            "system: must look like system-id@^1",
            "precedence.0: must be lowercase letters, digits, dots and dashes, starting with a letter or digit",
            "unknown key \"extra\"",
        )

        // When
        val actual = flawsOf(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same keys no manifest has are the same flaw`() {
        // Given
        val manifest = TOME + "extra: 1\nmore: 2\n"
        val expected = listOf(Flaw("", Problem.UnknownKeys(listOf("extra", "more"))))

        // When
        val actual = when (val read = manifestOf(manifest)) {
            is ManifestRead.Refused -> read.flaws
            is ManifestRead.Written, is ManifestRead.World -> emptyList()
        }

        // Then
        assertEquals(expected, actual)
    }
}
