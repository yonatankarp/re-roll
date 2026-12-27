package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// A value is read as YAML 1.2's core schema reads it, and a value that is not what a key holds is told what it is.
class ManifestShapeTest {
    @Test
    fun `an id that is not text is told what it is`() {
        // Given
        val expected = mapOf(
            "123" to "a number",
            "+12" to "a number",
            "0x1F" to "a number",
            "0o17" to "a number",
            "!!int \"5\"" to "a number",
            "1.0" to "a number",
            ".5" to "a number",
            ".nan" to ".nan",
            ".NaN" to ".nan",
            ".inf" to ".inf",
            "+.inf" to ".inf",
            "1e400" to ".inf",
            "-.inf" to "-.inf",
            "-.Inf" to "-.inf",
            "true" to "true or false",
            "True" to "true or false",
            "~" to "null",
            "null" to "null",
            "NULL" to "null",
            "{x: 1}" to "a map",
            "[x]" to "a list",
            "&x [*x]" to "a list",
        ).mapValues { (_, received) -> listOf("id: expected text, found $received") }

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
            tomeWith("version", "version: 1.0") to "version: expected text, found a number",
            TOME + "requires: tome\n" to "requires: expected a list, found text",
            TOME + "requires:\n" to "requires: expected a list, found null",
            TOME + "requires:\n  - tome\n" to "requires.0: expected a map, found text",
            TOME + "precedence: tome\n" to "precedence: expected a list, found text",
            TOME + "edition: 5\n" to "edition: expected text, found a number",
            TOME + "edition:\n" to "edition: expected text, found null",
            TOME + "attribution: [x]\n" to "attribution: expected text, found a list",
            TALE + "licence: [GPL-3.0-or-later]\n" to "licence: expected text, found a list",
            TALE + "licence:\n" to "licence: expected text, found null",
        ).mapValues { (_, flaw) -> listOf(flaw) }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure's licence that is no SPDX expression is told so`() {
        // Given
        val flaw = listOf("licence: must be an SPDX licence expression such as GPL-3.0-or-later")
        val expected = listOf("", "   ", "GPL 3", "the GPL", "MIT OR", "AND MIT", "MIT and Apache-2.0", "(MIT", "MIT)", "()", "MIT ()", "GPL-3.0+-x", "-MIT", "MIT) OR (Apache-2.0")
            .associate { TALE + "licence: \"$it\"\n" to flaw }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    // A rules plugin's licence is the SRD's or a book's, told in its attribution; only an adventure names one.
    @Test
    fun `a rules plugin names no licence`() {
        // Given
        val expected = listOf("unknown key \"licence\"")

        // When
        val actual = flawsOf(TOME + "licence: MIT\n")

        // Then
        assertEquals(expected, actual)
    }

    // An alias inside what it names: the list or the map is read as what it is where it is met again.
    @Test
    fun `a value met again inside itself is told what it is`() {
        // Given
        val expected = mapOf(
            TOME + "requires: &r [*r]\n" to "requires.0: expected a map, found a list",
            TOME + "requires: [&i {plugin: *i, version: ^1}]\n" to
                "requires.0.plugin: expected text, found a map",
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
            .associateWith { key -> listOf("$key: missing, expected text") }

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
            "- tome\n" to "a list",
            "tome" to "text",
        ).mapValues { (_, received) -> listOf("expected a map, found $received") }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }
}
