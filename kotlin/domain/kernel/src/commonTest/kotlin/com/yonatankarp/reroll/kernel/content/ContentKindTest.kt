package com.yonatankarp.reroll.kernel.content

import kotlin.test.Test
import kotlin.test.assertEquals

class ContentKindTest {
    // The kind part of the TypeScript ContentIdSchema: a lower-case letter, then lower-case letters and hyphens.
    @Test
    fun takesOnlyAPrefixAContentIdCouldCarry() {
        val expected = mapOf(
            "foe" to true, "monster-family" to true, "x" to true,
            "" to false, "Foe" to false, "1foe" to false, "foe/x" to false, "foe x" to false, "foe2" to false,
            "-foe" to false, "foe:x" to false,
        )
        assertEquals(expected, expected.mapValues { (prefix, _) -> runCatching { ContentKind(prefix) }.isSuccess })
    }
}
