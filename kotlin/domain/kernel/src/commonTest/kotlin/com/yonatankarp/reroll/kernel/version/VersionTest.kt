package com.yonatankarp.reroll.kernel.version

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class VersionTest {
    // CaretRange.of is for ranges written in code: the same rule as parse, but a bad range is an error, not a null.
    @Test
    fun `a range written in code must be valid`() {
        // Given
        val expected = "^1.2"
        val expectedRefusals = mapOf(
            "" to "Not a caret range: ",
            "1" to "Not a caret range: 1",
            "^" to "Not a caret range: ^",
            "^1.2.3.4" to "Not a caret range: ^1.2.3.4",
        )

        // When
        val actual = CaretRange.of("^1.2").toString()
        val actualRefusals = expectedRefusals.keys.associateWith { text ->
            assertFailsWith<IllegalArgumentException> { CaretRange.of(text) }.message
        }

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRefusals, actualRefusals)
    }

    // The same table the TypeScript engine is held to (tests/semver.test.ts), which follows npm's caret rules.
    @Test
    fun `caret range accepts what npm would`() {
        // Given
        val cases = listOf(
            Triple("1.0.0", "^1", true),
            Triple("1.9.3", "^1", true),
            Triple("2.0.0", "^1", false),
            Triple("1.2.0", "^1.2", true),
            Triple("1.1.9", "^1.2", false),
            Triple("1.3.0", "^1.2.5", true),
            Triple("1.2.4", "^1.2.5", false),
            Triple("1.2.5", "^1.2.5", true),
            Triple("0.2.5", "^0.2", true),
            Triple("0.3.0", "^0.2", false),
            Triple("0.3.0", "^0", true),
            Triple("0.0.3", "^0.0.3", true),
            Triple("0.0.4", "^0.0.3", false),
            Triple("0.0.2", "^0.0.3", false),
            Triple("0.0.9", "^0.0", true),
            Triple("0.1.0", "^0.0", false),
        )
        val expected: Map<String, Boolean?> =
            cases.associate { (version, range, accepted) -> "$version against $range" to accepted }

        // When
        val actual = cases.associate { (version, range, _) ->
            "$version against $range" to Version.parse(version)?.let { CaretRange.parse(range)?.accepts(it) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // VERSION_PATTERN of engine/kernel/semver.ts, /^\d+\.\d+\.\d+$/, and two recorded differences: a number is
    // read, so zeros before it are gone, and one too large for an Int is refused. Nothing else builds a version.
    @Test
    fun `a version is exactly three whole numbers`() {
        // Given
        val expected = mapOf(
            "10.0.27" to "10 0 27",
            "0.0.0" to "0 0 0",
            "1.2.3" to "1 2 3",
            "01.002.0003" to "1 2 3",
            "2147483647.0.0" to "2147483647 0 0",
            "" to null, "1" to null, "1.0" to null, "1.0.0.0" to null, "1.0.x" to null, "1..0" to null,
            "v1.0.0" to null, "1.0.0-beta" to null, "-1.0.0" to null, "1.-2.3" to null, "1.2.-3" to null,
            "+1.0.0" to null, " 1.0.0" to null, "1.0.0 " to null, "1.0.99999999999" to null, "2147483648.0.0" to null,
            // Digits of other scripts and a line end after the last number, which /^\d+\.\d+\.\d+$/ refuses too.
            "١.٢.٣" to null, "１.０.０" to null, "1.0.0\n" to null,
        )

        // When
        val actual = expected.keys.associateWith { text ->
            Version.parse(text)?.let { "${it.major} ${it.minor} ${it.patch}" }
        }

        // Then
        assertEquals(expected, actual)
    }

    // Version.of is for versions written in code: the same rule as parse, but a bad one is an error, not a null.
    @Test
    fun `a version written in code must be valid`() {
        // Given
        val expected = "1.2.3"
        val expectedRefusals = mapOf(
            "" to "Not a version: ",
            "1.2" to "Not a version: 1.2",
            "-1.-2.-3" to "Not a version: -1.-2.-3",
            "1.2.3.4" to "Not a version: 1.2.3.4",
        )

        // When
        val actual = Version.of("1.2.3").toString()
        val actualRefusals = expectedRefusals.keys.associateWith { text ->
            assertFailsWith<IllegalArgumentException> { Version.of(text) }.message
        }

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRefusals, actualRefusals)
    }

    @Test
    fun `a range is a caret and one to three whole numbers`() {
        // Given
        val malformed = listOf("", "^", "1", ">=1", "~1.2", "^1.2.3.4", "^1.x", "^1.", "^^1", "^99999999999")
        val expected = malformed.associateWith<String, CaretRange?> { null }

        // When
        val actual = malformed.associateWith(CaretRange::parse)

        // Then
        assertEquals(expected, actual)
    }

    // A range is equal to another written the same way, which is what lets a finding that holds one be compared.
    // In TypeScript a range is its text: "^1.2" is not "^1.2.0" nor "^1", though all three accept 1.2.0. Zeros
    // before a number are not kept (slice 1), so "^01" is "^1" here and another text there.
    @Test
    fun `ranges are equal when written with the same numbers`() {
        // Given
        val expected = mapOf(
            ("^1.2" to "^1.2") to true,
            ("^1.2" to "^1.2.0") to false,
            ("^1.2" to "^1") to false,
            ("^1" to "^1.0") to false,
            ("^1.2.3" to "^1.2.3") to true,
            ("^1.2.3" to "^1.2.4") to false,
            ("^1.2.3" to "^1.3.3") to false,
            ("^1.2.3" to "^2.2.3") to false,
            ("^0" to "^0") to true,
            ("^01" to "^1") to true,
        )

        // When
        val actual = expected.keys.associateWith { (one, other) -> CaretRange.of(one) == CaretRange.of(other) }

        // Then
        assertEquals(expected, actual)
    }
}
