package com.yonatankarp.reroll.kernel.plugin

import com.yonatankarp.reroll.kernel.version.Version
import kotlin.test.Test
import kotlin.test.assertEquals

class SystemRequirementTest {
    // The id and range read from each text, and which versions that range accepts.
    @Test
    fun `reads the system before the at sign and the range after it`() {
        // Given
        val expected = mapOf(
            "rules@^1" to ("rules" to mapOf(Version.of("1.4.0") to true, Version.of("2.0.0") to false)),
            "a.b@^1.2.3" to (
                "a.b" to mapOf(
                    Version.of("1.2.3") to true, Version.of("1.9.0") to true, Version.of("1.2.2") to false,
                    Version.of("2.0.0") to false,
                )
                ),
            "0@^0" to ("0" to mapOf(Version.of("0.3.0") to true, Version.of("1.0.0") to false)),
        )

        // When
        val actual = expected.mapValues { (text, row) ->
            SystemRequirement.parse(text)?.let { it.system.value to row.second.keys.associateWith(it.range::accepts) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // A part missing, a part malformed, a second at sign before, between and after, and space at either end. The
    // last one is well formed but for its size: a range part that does not fit an Int is refused on purpose
    // (CaretRange).
    @Test
    fun `rejects text that is not system at range`() {
        // Given
        val malformed = listOf(
            "", "@", "rules", "^1", "rules^1", "rules@", "@^1", "rules@1", "rules@^", "rules@~1", "rules@^1.2.3.4",
            "Rules@^1", "rules:^1", "^1@rules", "a@b@^1", "rules@@^1", "rules@^1@", "rules @^1", "rules@^1 ",
            " rules@^1", "rules@^1\n", "rules@^99999999999",
        )
        val expected = malformed.associateWith<String, SystemRequirement?> { null }

        // When
        val actual = malformed.associateWith(SystemRequirement::parse)

        // Then
        assertEquals(expected, actual)
    }
}
