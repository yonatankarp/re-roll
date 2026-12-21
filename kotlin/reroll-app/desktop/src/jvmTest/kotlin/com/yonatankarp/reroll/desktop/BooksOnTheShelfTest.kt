package com.yonatankarp.reroll.desktop

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The window lists the adventures of the player's books beside those the game ships, from the one storage it reads.
class BooksOnTheShelfTest {
    @Test
    fun `the adventures of the books beside the shipped plugins are listed after them`() {
        // Given
        val storage = Files.createTempDirectory("storage").toRealPath()
        storage.anAdventure("plugins", "shipped-tale")
        storage.anAdventure("books", "book-tale")
        val expected = listOf("shipped-tale", "book-tale")

        // When
        val actual = shippedAdventures(storage).adventures().map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventures of a content folder kept elsewhere are listed as the books after the shipped plugins`() {
        // Given
        val storage = Files.createTempDirectory("storage").toRealPath()
        val folder = Files.createTempDirectory("content-folder").toRealPath()
        storage.anAdventure("plugins", "shipped-tale")
        folder.anAdventure(".", "book-tale")
        val expected = listOf("shipped-tale", "book-tale")

        // When
        val actual = shippedAdventures(storage, mapOf("books" to folder)).adventures().map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }
}

/** A D&D adventure of one scene, [id], under the [root] of this storage. */
private fun Path.anAdventure(root: String, id: String) {
    val adventure = resolve("$root/adventures/$id").createDirectories()
    adventure.resolve("plugin.yaml").writeText(
        "id: $id\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
    )
    adventure.resolve("adventure.yaml").writeText("title: $id\nstartScene: start\n")
    adventure.resolve("scenes.yaml").writeText("- { id: start, text: S }\n")
}
