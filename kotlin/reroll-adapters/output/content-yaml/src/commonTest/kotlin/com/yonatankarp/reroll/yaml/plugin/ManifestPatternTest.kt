package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

private const val NOT_AN_ID = "must be lowercase letters, digits, dots and dashes, starting with a letter or digit"
private const val NOT_A_RANGE = "must be a caret range such as ^1"
private const val NOT_A_DISTRIBUTION = "must be one of \"shipped\", \"private\""

// Text that is not what a key says it holds: an id, a version, a caret range, a system with its range, a distribution.
class ManifestPatternTest {
    @Test
    fun `text of the wrong form is told the form it must have`() {
        // Given
        val expected = mapOf(
            tomeWith("id", "id: Tome") to "id: $NOT_AN_ID",
            tomeWith("version", "version: v1") to "version: must be x.y.z",
            tomeWith("version", "version: \"1.0\"") to "version: must be x.y.z",
            tomeWith("sdk", "sdk: \"1\"") to "sdk: $NOT_A_RANGE",
            tomeWith("system", "system: d6") to "system: must look like system-id@^1",
            tomeWith("distribution", "distribution: public") to "distribution: $NOT_A_DISTRIBUTION",
            tomeWith("distribution", "distribution: 1") to "distribution: $NOT_A_DISTRIBUTION",
            tomeWithout("distribution") to "distribution: $NOT_A_DISTRIBUTION",
            TOME + "precedence: [tome, Tome]\n" to "precedence.1: $NOT_AN_ID",
        ).mapValues { (_, flaw) -> listOf(flaw) }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a requirement is told what is wrong with its plugin and its range`() {
        // Given
        val manifest = TOME + "requires:\n  - { plugin: Tome, version: 1.0.0 }\n"
        val expected = listOf("requires.0.plugin: $NOT_AN_ID", "requires.0.version: $NOT_A_RANGE")

        // When
        val actual = flawsOf(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bad requirement is found wherever it is listed`() {
        // Given
        val requirements = listOf("a", "b", "c").map { "{ plugin: $it, version: ^1 }" }
        fun breaking(place: Int, broken: String) = TOME + "requires:\n" +
            requirements.mapIndexed { at, it -> "  - ${if (at == place) broken else it}\n" }.joinToString("")
        val expected = mapOf(
            breaking(0, "{ plugin: A, version: ^1 }") to "requires.0.plugin: $NOT_AN_ID",
            breaking(1, "{ plugin: B, version: ^1 }") to "requires.1.plugin: $NOT_AN_ID",
            breaking(2, "{ plugin: c, version: \"1\" }") to "requires.2.version: $NOT_A_RANGE",
        ).mapValues { (_, flaw) -> listOf(flaw) }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }
}
