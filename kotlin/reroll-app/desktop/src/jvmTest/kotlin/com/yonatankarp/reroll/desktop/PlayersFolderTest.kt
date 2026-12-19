package com.yonatankarp.reroll.desktop

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.test.Test
import kotlin.test.assertEquals

// Where each system keeps the player's content folder, for a player whose home is /home/ash: where the game kept it
// before, so the books a player installed then are found. A folder the environment names counts only as a whole path.
class PlayersFolderTest {
    private val home = Path.of("/home/ash")
    private val root: Path = Path.of("").toAbsolutePath().root
    private val roamingAppData = root.resolve("data/roaming")
    private val dataFolder = root.resolve("data/ash")
    private val nothingSet: (String) -> String? = { null }

    @Test
    fun `a mac keeps the content folder in application support under the games bundle id`() {
        // Given
        val expected = Path.of("/home/ash/Library/Application Support/app.re-roll.desktop/plugins")

        // When
        val actual = playersFolder(home, "Mac OS X", nothingSet)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `windows keeps the content folder in the roaming app data it names`() {
        // Given
        val expected = roamingAppData.resolve("app.re-roll.desktop/plugins")

        // When
        val actual = playersFolder(home, "Windows 11") { if (it == "APPDATA") roamingAppData.toString() else null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `linux keeps the content folder in the data folder it names`() {
        // Given
        val expected = dataFolder.resolve("app.re-roll.desktop/plugins")

        // When
        val actual = playersFolder(home, "Linux") { if (it == "XDG_DATA_HOME") dataFolder.toString() else null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `linux that names no data folder keeps the content folder under home`() {
        // Given
        val expected = Path.of("/home/ash/.local/share/app.re-roll.desktop/plugins")

        // When
        val actual = playersFolder(home, "Linux", nothingSet)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a content folder not there yet is made with a folder for each kind of content`() {
        // Given
        val folder = Files.createTempDirectory("app-data").resolve("app.re-roll.desktop/plugins")
        val expected = listOf("adventures", "assets", "library", "rules", "worlds")

        // When
        madeWithItsFolders(folder)
        val actual = folder.listDirectoryEntries().filter { it.isDirectory() }.map { it.name }.sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each system opens a folder with its own opener`() {
        // Given
        val systems = listOf("Mac OS X" to "open", "Windows 11" to "explorer", "Linux" to "xdg-open")
        val expected = systems.map { it.second }

        // When
        val actual = systems.map { openerOf(it.first) }

        // Then
        assertEquals(expected, actual)
    }
}
