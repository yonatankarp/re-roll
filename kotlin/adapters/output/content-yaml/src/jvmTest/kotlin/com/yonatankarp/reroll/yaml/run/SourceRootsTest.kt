package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The roots a source is given are checked as it is built, not when it first lists or opens an adventure.
class SourceRootsTest {
    @Test
    fun `a source whose roots would read outside the storage is refused as it is built`() {
        // Given
        val storage = aStorage { emptyFolder("plugins") }
        val roots = listOf("../x", "/tmp", "")
        val expected = roots.map { "path escapes storage root: $it/rules" }

        // When
        val actual = roots.map { root -> assertFailsWith<IllegalArgumentException> { storage.source("plugins", root) }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a source whose roots all stay inside the storage is built and lists what they hold`() {
        // Given
        val storage = aStorage { manifest("plugins/adventures/tale") }
        val expected = listOf("tale")

        // When
        val actual = storage.source("plugins", "./plugins").adventures().map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }
}
