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
            TOME + "extra: 1\n" to listOf("Unrecognized key: \"extra\""),
            TOME + "zeta: 1\nalpha: 2\n" to listOf("Unrecognized keys: \"zeta\", \"alpha\""),
            TOME + "requires:\n  - { plugin: tome, version: ^1, why: x }\n" to
                listOf("requires.0: Unrecognized key: \"why\""),
            "<<: {id: tome}\n" + tomeWithout("id") to
                listOf("id: Invalid input: expected string, received undefined", "Unrecognized key: \"<<\""),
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
            "requires.0.plugin: Invalid input: expected string, received undefined",
            "requires.0.version: Invalid input: expected string, received undefined",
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
            "id: Invalid string: must match pattern /^[a-z0-9][a-z0-9.-]*$/",
            "version: must be x.y.z",
            "sdk: must be a caret range such as ^1",
            "requires.0: Invalid input: expected object, received string",
            "requires.1.plugin: Invalid string: must match pattern /^[a-z0-9][a-z0-9.-]*$/",
            "requires.1.version: must be a caret range such as ^1",
            "requires.1: Unrecognized key: \"x\"",
            "distribution: Invalid option: expected one of \"shipped\"|\"private\"",
            "edition: Invalid input: expected string, received number",
            "system: must look like system-id@^1",
            "precedence.0: Invalid string: must match pattern /^[a-z0-9][a-z0-9.-]*$/",
            "Unrecognized key: \"extra\"",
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
