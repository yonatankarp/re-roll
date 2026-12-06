package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// A file is read as one YAML 1.2 document or not at all. Why not is the YAML reader's own words.
class YamlDocumentTest {
    private fun readable(text: String): Boolean = when (YamlDocument.of(text)) {
        is YamlDocument.Read -> true
        is YamlDocument.Unreadable -> false
    }

    @Test
    fun `text that is not one YAML document cannot be read`() {
        // Given
        val expected = mapOf(
            "id: [unclosed" to false,
            "id: tome\n---\nid: again\n" to false,
            "id: tome\nid: tome\n" to false,
            "a:\n  b: 1\n  b: 2\n" to false,
            "? [a]\n: b\n" to false,
            TOME to true,
        )

        // When
        val actual = expected.keys.associateWith(::readable)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key written twice in one map is named`() {
        // Given
        val expected = YamlDocument.Unreadable("the key \"b\" is written twice in one map")

        // When
        val actual = YamlDocument.of("a:\n  b: 1\n  b: 2\n")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a byte order mark before the text is not read as part of it`() {
        // Given
        val expected = listOf("tome", "rules", "1.0.0", "^1", "d6@^1")

        // When
        val actual = keptOf("\uFEFF" + TOME)

        // Then
        assertEquals(expected, actual)
    }

    // The YAML reader keeps a key as it is written, where some readers turn a number into another text.
    @Test
    fun `a key is kept as written`() {
        // Given
        val expected = listOf("Unrecognized keys: \"1.0\", \"true\", \"~\"")

        // When
        val actual = flawsOf(TOME + "1.0: x\ntrue: y\n~: z\n")

        // Then
        assertEquals(expected, actual)
    }
}
