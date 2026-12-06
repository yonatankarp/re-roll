package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// A version and a range are whole numbers that fit an Int. Zeros written before a number are not kept, and a number
// past the largest Int is refused as no version or no range at all.
class ManifestVersionTest {
    @Test
    fun `zeros written before a number are read as the number`() {
        // Given
        val manifest = tomeWith("version", "version: 01.002.0003").replace("sdk: ^1", "sdk: ^01")
            .replace("d6@^1", "d6@^01.0") + "requires:\n  - { plugin: srd, version: ^001 }\n"
        val expected = listOf("tome", "rules", "1.2.3", "^1", "d6@^1.0", "srd ^1")

        // When
        val actual = keptOf(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the largest whole number is a part of a version`() {
        // Given
        val expected = "2147483647.0.0"

        // When
        val actual = keptOf(tomeWith("version", "version: 2147483647.0.0"))[2]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number past the largest whole number is refused wherever it is written`() {
        // Given
        val expected = mapOf(
            tomeWith("version", "version: 2147483648.0.0") to "version: must be x.y.z",
            tomeWith("version", "version: 99999999999.0.0") to "version: must be x.y.z",
            tomeWith("sdk", "sdk: ^99999999999") to "sdk: must be a caret range such as ^1",
            tomeWith("system", "system: d6@^99999999999") to "system: must look like system-id@^1",
            TOME + "requires:\n  - { plugin: srd, version: ^1.99999999999 }\n" to
                "requires.0.version: must be a caret range such as ^1",
        ).mapValues { (_, flaw) -> listOf(flaw) }

        // When
        val actual = expected.keys.associateWith(::flawsOf)

        // Then
        assertEquals(expected, actual)
    }
}
