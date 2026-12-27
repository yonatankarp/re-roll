package com.yonatankarp.reroll.yaml.install

import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import kotlin.io.path.walk
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// A zip picked by the player is unpacked into their content folder once it is checked, beside the plugins the game
// ships, which it may not replace.
class ZipInstallerTest {
    @Test
    fun `a plugins zip is unpacked into the content folder and told by the plugin it held`() {
        // Given
        val game = aGame()
        val zip = aZip("my-tale/plugin.yaml" to TALE, "my-tale/scenes.yaml" to "[]")
        val expected = ZipInstalled.Installed(listOf("tale")) to listOf("adventures/tale/plugin.yaml", "adventures/tale/scenes.yaml")

        // When
        val actual = game.installer.install(zip) to filesIn(game.books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installed adventure is found the next time the folders are scanned`() {
        // Given
        val game = aGame()
        val expected = listOf("books/adventures/tale")

        // When
        game.installer.install(aZip("plugin.yaml" to TALE))
        val actual = scanPlugins(game.folders, ROOTS).plugins.map { it.root }.filter { it.startsWith("books/") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin installed again is replaced whole so a file it no longer holds is gone`() {
        // Given
        val game = aGame()
        game.installer.install(aZip("plugin.yaml" to TALE, "scenes.yaml" to "[]", "old.md" to "the first copy's"))
        val expected = listOf("adventures/tale/plugin.yaml", "adventures/tale/scenes.yaml")

        // When
        game.installer.install(aZip("plugin.yaml" to TALE, "scenes.yaml" to "[]"))
        val actual = filesIn(game.books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book holding an adventure and its pictures is told by the adventure alone`() {
        // Given
        val game = aGame()
        val zip = aZip("adventures/tale/plugin.yaml" to TALE, "assets/tale/cover.png" to "p")
        val expected = ZipInstalled.Installed(listOf("tale"))

        // When
        val actual = game.installer.install(zip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book of pictures and text alone is told by its parts names`() {
        // Given
        val game = aGame()
        val zip = aZip("assets/tale/cover.png" to "p", "library/tale/one.md" to "x")
        val expected = ZipInstalled.Installed(listOf("tale", "tale"))

        // When
        val actual = game.installer.install(zip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's glossary is put in the library as one file`() {
        // Given
        val game = aGame()
        val zip = aZip("adventures/tale/plugin.yaml" to TALE, "library/glossary.json" to "{\"terms\": []}")
        val expected = "{\"terms\": []}"

        // When
        game.installer.install(zip)
        val actual = game.books.resolve("library/glossary.json").readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file that is no zip is refused and nothing is written`() {
        // Given
        val game = aGame()
        val expected = ZipInstalled.Refused("That file isn't a zip the game can read.") to emptyList<String>()

        // When
        val actual = game.installer.install("hello, not a zip".toByteArray()) to filesIn(game.books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin the game ships is never replaced`() {
        // Given
        val game = aGame { plugin("plugins/adventures/goblin-ambush", kind = "adventure") }
        val zip = aZip("plugin.yaml" to aManifest("goblin-ambush"))
        val expected = ZipInstalled.Refused("The game already ships a plugin called goblin-ambush, so this one can't replace it.")

        // When
        val actual = game.installer.install(zip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file whose name a system reads as a drive or a stream is refused and nothing is put in place`() {
        // Given
        val game = aGame()
        val zip = aZip("plugin.yaml" to TALE, "c:evil.yaml" to "x")
        val expected = ZipInstalled.Refused("adventures/tale/c:evil.yaml isn't a file adventures/ may hold") to emptyList<String>()

        // When
        val actual = game.installer.install(zip) to filesIn(game.books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file under the glossary's name is refused and the glossary there is kept`() {
        // Given
        val game = aGame()
        game.installer.install(aZip("library/glossary.json" to "{}"))
        val zip = aZip("library/glossary.json/../../../evil.md" to "x")
        val expected = ZipInstalled.Refused("library/glossary.json/../../../evil.md isn't a file library/ may hold") to "{}"

        // When
        val actual = game.installer.install(zip) to game.books.resolve("library/glossary.json").readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part whose path climbs out or is hidden is refused as it is written even past the plan`() {
        // Given
        val books = Files.createTempDirectory("content-folder")
        val zip = aZip("plugin.yaml" to TALE, "../evil.yaml" to "x", ".hidden.yaml" to "x")
        val climbing = Part(PartFolder.Adventures, "tale", mapOf("plugin.yaml" to "plugin.yaml", "../evil.yaml" to "../evil.yaml"))
        val hidden = Part(PartFolder.Adventures, "tale", mapOf("plugin.yaml" to "plugin.yaml", ".hidden.yaml" to ".hidden.yaml"))
        val expected = listOf(
            Unpacked.Refused("adventures/tale/../evil.yaml isn't a file adventures/ may hold"),
            Unpacked.Refused("adventures/tale/.hidden.yaml isn't a file adventures/ may hold"),
        ) to emptyList<String>()

        // When
        val actual = listOf(unpack(zip, listOf(climbing), books), unpack(zip, listOf(hidden), books)) to filesIn(books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what an install cut short left in the staging folder is never put in place`() {
        // Given
        val game = aGame()
        game.books.resolve("$INSTALLING/adventures/tale").createDirectories().resolve("stale.md").writeText("left by a crash")
        val expected = listOf("adventures/tale/plugin.yaml")

        // When
        game.installer.install(aZip("plugin.yaml" to TALE))
        val actual = filesIn(game.books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip that unpacks to more than it may is too big and is not read to its end`() {
        // Given
        val zip = aZip("plugin.yaml" to TALE, "scenes.yaml" to "x".repeat(2000))
        val expected = Listing.TooBig

        // When
        val actual = Listing.of(zip, most = 1000)

        // Then
        assertEquals(expected, actual)
    }

    // A game whose shipped folder holds what [ships], and its player's content folder, empty, placed as its books.
    private fun aGame(ships: Storage.() -> Unit = { emptyFolder("plugins") }): Game {
        val shipped = aStorage(ships)
        val books = Files.createTempDirectory("content-folder")
        val folders = Folders(shipped.folder, mapOf("books" to books))
        return Game(folders, books, ZipInstaller(folders, ROOTS, books))
    }

    private class Game(val folders: Folders, val books: Path, val installer: ZipInstaller)

    // Every file of [folder], hidden ones too, by its path there, in order.
    private fun filesIn(folder: Path): List<String> =
        folder.walk().filter { it.isRegularFile() }.map { folder.relativize(it).invariantSeparatorsPathString }.sorted().toList()
}

private val ROOTS = listOf("plugins", "books")
