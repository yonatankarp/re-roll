package com.yonatankarp.reroll.fidelity

import com.yonatankarp.reroll.yaml.library.headingsOf
import kotlin.test.Test
import kotlin.test.assertEquals

// A library heading's body as the text check's TypeScript dump trimmed it, JavaScript's whitespace and not Kotlin's.
class HeadingBodyTest {
    @Test
    fun `a body is trimmed of a byte order mark and keeps a file separator as the TypeScript dump did`() {
        // Given
        val markdown = listOf("# A\n﻿body﻿\n", "# A\n\u001Cbody\u001C")
        val expected = listOf("body", "\u001Cbody\u001C")

        // When
        val actual = markdown.map { headingsOf("bk", "0001-a.md", it).single().body }

        // Then
        assertEquals(expected, actual)
    }
}
