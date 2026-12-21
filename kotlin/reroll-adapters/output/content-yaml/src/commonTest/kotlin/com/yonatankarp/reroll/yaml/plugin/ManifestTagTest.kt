package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// A core tag says what a scalar is only where the core schema reads its text as that: `!!int 0x1F` is a number, and
// `!!int abc` the text abc.
class ManifestTagTest {
    private val badId = listOf("id: must be lowercase letters, digits, dots and dashes, starting with a letter or digit")

    private fun idOf(text: String): List<String> = when (val read = manifestOf(text)) {
        is ManifestRead.Written -> listOf("id ${read.manifest.id}")
        is ManifestRead.Refused -> read.flaws.map { it.message }
        is ManifestRead.World -> error("A world: ${read.id}")
    }

    private fun received(shape: String) = listOf("id: expected text, found $shape")

    @Test
    fun `a core tag on text the schema does not read as that tag leaves the text`() {
        // Given
        val expected = mapOf(
            "!!int abc" to listOf("id abc"),
            "!!float abc" to listOf("id abc"),
            "!!float 0x10" to listOf("id 0x10"),
            "!!float \"\"" to badId,
            "!!float 1_0" to badId,
            "!!float 1" to listOf("id 1"),
            "!!float -.NaN" to badId,
            "!!int 1.5" to listOf("id 1.5"),
            "!!bool yes" to listOf("id yes"),
            "!!bool 1" to listOf("id 1"),
            "!!null x" to listOf("id x"),
        )

        // When
        val actual = expected.keys.associateWith { value -> idOf(tomeWith("id", "id: $value")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a core tag on text the schema reads as that tag gives that value`() {
        // Given
        val expected = mapOf(
            "!!int \"12\"" to received("a number"),
            "!!int 0x1F" to received("a number"),
            "!<tag:yaml.org,2002:int> 5" to received("a number"),
            "!!float .inf" to received(".inf"),
            "!!bool True" to received("true or false"),
            "!!null ~" to received("null"),
            "!!null \"\"" to received("null"),
        )

        // When
        val actual = expected.keys.associateWith { value -> idOf(tomeWith("id", "id: $value")) }

        // Then
        assertEquals(expected, actual)
    }
}
