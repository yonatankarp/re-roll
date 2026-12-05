package com.yonatankarp.reroll.kernel.version

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class VersionTest {
    // CaretRange.of is for ranges written in code: the same rule as parse, but a bad range is an error, not a null.
    @Test
    fun aRangeWrittenInCodeMustBeValid() {
        assertEquals("^1.2", CaretRange.of("^1.2").toString())
        for (text in listOf("", "1", "^", "^1.2.3.4")) {
            assertFailsWith<IllegalArgumentException>("\"$text\"") { CaretRange.of(text) }
        }
    }

    // The same table the TypeScript engine is held to (tests/semver.test.ts), which follows npm's caret rules.
    @Test
    fun caretRangeAcceptsWhatNpmWould() {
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
        for ((version, range, expected) in cases) {
            val accepted = assertNotNull(CaretRange.parse(range)).accepts(assertNotNull(Version.parse(version)))
            assertEquals(expected, accepted, "$version against $range")
        }
    }

    @Test
    fun aVersionIsExactlyThreeWholeNumbers() {
        assertEquals(Version(10, 0, 27), Version.parse("10.0.27"))
        for (text in listOf("", "1", "1.0", "1.0.0.0", "1.0.x", "1..0", "v1.0.0", "1.0.0-beta", "-1.0.0", " 1.0.0", "1.0.99999999999")) {
            assertNull(Version.parse(text), "\"$text\" should not parse")
        }
    }

    @Test
    fun aRangeIsACaretAndOneToThreeWholeNumbers() {
        for (text in listOf("", "^", "1", ">=1", "~1.2", "^1.2.3.4", "^1.x", "^1.", "^^1", "^99999999999")) {
            assertNull(CaretRange.parse(text), "\"$text\" should not parse")
        }
    }
}
