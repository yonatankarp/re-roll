package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// A root may be placed in a folder of its own, elsewhere, as an installed game keeps the player's content folder: it
// is read under its root's name, and only inside its own folder.
class FoldersTest {
    @Test
    fun `a plugin of a root placed elsewhere is found under the roots name`() {
        // Given
        val shipped = aStorage { plugin("plugins/rules/core") }
        val player = aStorage { plugin("adventures/tale", kind = "adventure") }
        val folders = Folders(shipped.folder, mapOf("books" to player.folder))
        val expected = listOf("plugins/rules/core", "books/adventures/tale")

        // When
        val actual = scanPlugins(folders, listOf("plugins", "books")).plugins.map { it.root }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file of a root placed elsewhere is read from its own folder`() {
        // Given
        val shipped = aStorage { file("books/adventures/tale/notes.md", "the shipped folder's") }
        val player = aStorage { file("adventures/tale/notes.md", "the player's") }
        val folders = Folders(shipped.folder, mapOf("books" to player.folder))
        val expected = "read: the player's"

        // When
        val actual = fileText(folders, "books/adventures/tale/notes.md").told

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a path that climbs out of a root placed elsewhere is not read`() {
        // Given
        val shipped = aStorage { file("secret.md", "not the player's") }
        val player = aStorage { emptyFolder("adventures") }
        val folders = Folders(player.folder, mapOf("books" to player.folder.resolve("adventures")))
        val expected = "failed: path escapes storage root: books/../../${shipped.folder.fileName}/secret.md"

        // When
        val actual = fileText(folders, "books/../../${shipped.folder.fileName}/secret.md").told

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a root placed elsewhere is not told as a link outside`() {
        // Given
        val shipped = aStorage { emptyFolder("plugins") }
        val player = aStorage { emptyFolder("adventures") }
        val folders = Folders(shipped.folder, mapOf("books" to player.folder))
        val expected = emptyList<String>()

        // When
        val actual = rootsOutside(folders, listOf("plugins", "books"))

        // Then
        assertEquals(expected, actual)
    }

    /** What came of a read, in words: what the file says, or why it failed, or that there is no file. */
    private val FileText.told: String
        get() = when (this) {
            FileText.Missing -> "missing"
            is FileText.Failed -> "failed: $reason"
            is FileText.Read -> "read: $text"
        }
}
