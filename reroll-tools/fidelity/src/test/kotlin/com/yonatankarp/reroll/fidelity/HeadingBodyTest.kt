package com.yonatankarp.reroll.fidelity

import com.yonatankarp.reroll.yaml.library.headingsOf
import kotlin.test.Test
import kotlin.test.assertEquals

// A library heading's body as the text check reads it: trimmed of a byte order mark, which Kotlin's trim keeps, and
// not of a file separator, which Kotlin's trim takes.
class HeadingBodyTest {
    @Test
    fun `a body is trimmed of a byte order mark and keeps a file separator`() {
        // Given
        val markdown = listOf("# A\n﻿body﻿\n", "# A\n\u001Cbody\u001C")
        val expected = listOf("body", "\u001Cbody\u001C")

        // When
        val actual = markdown.map { headingsOf("bk", "0001-a.md", it).single().body }

        // Then
        assertEquals(expected, actual)
    }
}
