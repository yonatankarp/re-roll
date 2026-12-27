package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.run.manifest
import kotlin.test.Test
import kotlin.test.assertEquals

// The book a rules plugin ships in its library is checked: it opens, and each entry of its index is a section to read.
class ShippedLibraryCheckTest {
    private val library = "main/rules/lore/library"
    private val index = "$library/index.json"

    @Test
    fun `a shipped book whose index has no title cannot be opened`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/lore")
            file(index, """{ "entries": [] }""")
        }
        val expected = listOf(Issue("lore", index, "Its index.json has no title or no entries."))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry of a shipped book that names no file of it is told`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/lore")
            file(index, """{ "title": "Lore", "entries": [{ "path": ["Prone"], "file": "0001-prone.md" }, { "path": ["Grappled"] }] }""")
            file("$library/0001-prone.md", "### Prone\n")
        }
        val expected = listOf(Issue("lore", index, "entry 1 names no heading or no file of the book"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry of a shipped book whose file is not there is told`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/lore")
            file(index, """{ "title": "Lore", "entries": [{ "path": ["Prone"], "file": "0001-prone.md" }] }""")
        }
        val expected = listOf(Issue("lore", index, "entry 0: 0001-prone.md can't be read"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shipped book whose every entry is a section to read is not told`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/lore")
            file(index, """{ "title": "Lore", "entries": [{ "path": ["Prone"], "file": "0001-prone.md" }] }""")
            file("$library/0001-prone.md", "### Prone\n")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }
}
