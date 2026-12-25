package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.library.BookSections
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The SRD 5.2 as it ships beside the adventure a, whose condition Dazed names its book b's headings 0001-dazed, which
 * a re-save moved to 0002-dazed, and 0009-gone, which no heading has; and b's library, with its record of section ids.
 */
@OptIn(ExperimentalPathApi::class)
private fun aShelfWithItsBook(): Path {
    val storage = Files.createTempDirectory("library-words-sections").toRealPath()
    Runtime.getRuntime().addShutdownHook(Thread { storage.deleteRecursively() })
    val repository = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })
    repository.resolve("plugins/rules/srd52")
        .copyToRecursively(storage.resolve("plugins/rules/srd52").createParentDirectories(), followLinks = false, overwrite = false)
    val files = mapOf(
        "plugins/adventures/a/plugin.yaml" to "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
            "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: shipped\n",
        "plugins/adventures/a/adventure.yaml" to "title: T\nstartScene: start\n",
        "plugins/adventures/a/scenes.yaml" to "- { id: start, text: S }\n",
        "plugins/adventures/a/conditions/c.yaml" to
            "- { id: 'a:condition/dazed', name: Dazed, source: Here, text: Dazed., library: ['b/0001-dazed', 'b/0009-gone'] }\n",
        "plugins/library/b/0002-dazed.md" to "## Dazed\n",
        "plugins/library/b/ids.json" to """{"ids": ["0002-dazed"], "aliases": {"0001-dazed": "0002-dazed"}}""",
    )
    for ((name, text) in files) {
        val file = storage.resolve(name)
        file.parent.createDirectories()
        file.writeText(text)
    }
    return storage
}

// The words of a run's content give each entry's library sections where its books hold them now, so the game can open
// the rules for it in the book: a moved heading by where it went, and none that no heading has.
class LibraryWordsSectionsTest {
    private fun wordsOfTheShelf(): LibraryWords {
        val storage = aShelfWithItsBook()
        val catalog = scanPlugins(Folders(storage), listOf("plugins"))
        val content = when (val selection = Selection.of(catalog.installed, PluginId.of("a"), listOf(InstalledDnd.definition))) {
            is Selection.Selected -> readContent(Folders(storage), catalog, selection, InstalledDnd.files, InstalledDnd.story)
            is Selection.Refused -> error("Refused: ${selection.findings}")
        }
        return when (content) {
            is Content.Read -> LibraryWords(content.library, content.tokens, content.roots.getValue(PluginId.of("a")), BookSections.under(Folders(storage), listOf("plugins")))
            is Content.Refused -> error("Refused: ${content.issues}")
        }
    }

    @Test
    fun `a condition opens its moved heading where it is now and leaves out the one no heading has`() {
        // Given
        val expected = listOf("b/0002-dazed")

        // When
        val actual = wordsOfTheShelf().sections(requireNotNull(ContentId.parse("a:condition/dazed")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry the content does not hold has no section`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = wordsOfTheShelf().sections(requireNotNull(ContentId.parse("a:condition/gone")))

        // Then
        assertEquals(expected, actual)
    }
}
