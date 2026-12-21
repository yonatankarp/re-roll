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

    @Test
    fun `a root that is a link to a folder outside the storage is told as outside and never read`() {
        // Given
        val away = aStorage { manifest("adventures/tale") }
        val storage = aStorage {
            emptyFolder("plugins")
            link("books", away.folder.toString())
        }
        val expected = listOf("books") to emptyList<String>()

        // When
        val source = storage.source("plugins", "books", "nowhere")
        val actual = source.rootsOutside() to source.adventures().map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a root that is a link to a folder inside the storage is read and not told`() {
        // Given
        val storage = aStorage {
            manifest("main/adventures/tale")
            link("books", "main")
        }
        val expected = emptyList<String>() to listOf("tale")

        // When
        val source = storage.source("books")
        val actual = source.rootsOutside() to source.adventures().map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }
}
