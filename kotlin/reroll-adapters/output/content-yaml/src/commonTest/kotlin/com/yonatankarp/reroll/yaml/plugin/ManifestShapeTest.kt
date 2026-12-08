package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// A value is read as YAML 1.2's core schema reads it, and a value that is not what a key holds is told what it is.
class ManifestShapeTest {
    @Test
    fun `an id that is not text is told what it is`() {
        // Given
        val expected = mapOf(
            "123" to "number",
            "+12" to "number",
            "0x1F" to "number",
            "0o17" to "number",
            "!!int \"5\"" to "number",
            "1.0" to "number",
            ".5" to "number",
            ".nan" to "NaN",
            ".NaN" to "NaN",
            ".inf" to "Infinity",
            "+.inf" to "Infinity",
            "1e400" to "Infinity",
            "-.inf" to "-Infinity",
            "-.Inf" to "-Infinity",
            "true" to "boolean",
            "True" to "boolean",
            "~" to "null",
            "null" to "null",
            "NULL" to "null",
            "{x: 1}" to "object",
            "[x]" to "array",
            "&x [*x]" to "array",
        ).mapValues { (_, received) -> listOf("id: Invalid input: expected string, received $received") }

        // When
        val actual = expected.keys.associateWith { value -> flawsOf(tomeWith("id", "id: $value")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id written as text in any way reads`() {
        // Given
        val expected = mapOf(
            "yes" to "yes",
            "2001-12-14" to "2001-12-14",
            "!!str 123" to "123",
            "'null'" to "null",
            "\"1\"" to "1",
            "!foo bar" to "bar",
        )

        // When
        val actual = expected.keys.associateWith { value -> keptOf(tomeWith("id", "id: $value")).first() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each key is told the shape it must have`() {
        // Given
        val expected = mapOf(
            tomeWith("version", "version: 1.0") to "version: Invalid input: expected string, received number",
            TOME + "requires: tome\n" to "requires: Invalid input: expected array, received string",
            TOME + "requires:\n" to "requires: Invalid input: expected array, received null",
            TOME + "requires:\n  - tome\n" to "requires.0: Invalid input: expected object, received string",
            TOME + "precedence: tome\n" to "precedence: Invalid input: expected array, received string",
            TOME + "edition: 5\n" to "edition: Invalid input: expected string, received number",
            TOME + "edition:\n" to "edition: Invalid input: expected string, received null",
            TOME + "attribution: [x]\n" to "attribution: Invalid input: expected string, received array",
        ).mapValues { (_, flaw) -> listOf(flaw) }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    // An alias inside what it names: the list or the map is read as what it is where it is met again.
    @Test
    fun `a value met again inside itself is told what it is`() {
        // Given
        val expected = mapOf(
            TOME + "requires: &r [*r]\n" to "requires.0: Invalid input: expected object, received array",
            TOME + "requires: [&i {plugin: *i, version: ^1}]\n" to
                "requires.0.plugin: Invalid input: expected string, received object",
        ).mapValues { (_, flaw) -> listOf(flaw) }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key that must be written is told it is missing`() {
        // Given
        val expected = listOf("id", "version", "sdk", "system")
            .associateWith { key -> listOf("$key: Invalid input: expected string, received undefined") }

        // When
        val actual = expected.keys.associateWith { key -> flawsOf(tomeWithout(key)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a manifest that is not a map is told what it is`() {
        // Given
        val expected = mapOf(
            "" to "null",
            "# nothing here\n" to "null",
            "- tome\n" to "array",
            "tome" to "string",
        ).mapValues { (_, received) -> listOf("Invalid input: expected object, received $received") }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }
}
