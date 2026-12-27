package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped adventure is passed on, so it names its licence; a private one is the owner's own (#321).
class LicenceCheckTest {
    @Test
    fun `a shipped adventure that names no licence is told`() {
        // Given
        val storage = aStorage { tale(licence = null) }
        val expected = listOf(
            ofTale("plugin.yaml", "a shipped adventure must name its licence, an SPDX expression such as GPL-3.0-or-later"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a private adventure need not name a licence`() {
        // Given
        val storage = aStorage { tale(private = true) }
        val expected = emptyList<Any>()

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }
}
