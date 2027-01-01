package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndPredicate
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.story.adventure.Adventure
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
import kotlin.io.path.moveTo
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The SRD 5.2 as it ships beside the adventure a, whose condition Dazed names its book b's headings 0002-dazed#lasting,
 * 0001-dazed, which a re-save moved to 0002-dazed, and 0009-gone, which no heading has; and b's library, with its record
 * of section ids; and b's art index, whose one picture is the fighter class's own.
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
            "- { id: 'a:condition/dazed', name: Dazed, source: Here, text: Dazed., library: ['b/0002-dazed#lasting', 'b/0001-dazed', 'b/0009-gone'] }\n",
        "plugins/library/b/0002-dazed.md" to "## Dazed\n### Lasting\n",
        "plugins/assets/b/index.json" to """[{"file": "fighter.webp", "classes": ["srd52:class/fighter"], "primary": true}]""",
        "plugins/library/b/ids.json" to """{"ids": ["0002-dazed", "0002-dazed#lasting"], "aliases": {"0001-dazed": "0002-dazed"}}""",
    )
    for ((name, text) in files) {
        val file = storage.resolve(name)
        file.parent.createDirectories()
        file.writeText(text)
    }
    return storage
}

// The words of a run's content give each entry's library sections where its books hold them now, so the game can open
// the rules for it in the book: a moved heading by where it went, and one that no heading has as written, for the check
// of the content to tell.
class LibraryWordsSectionsTest {
    private fun wordsOfTheShelf(): LibraryWords {
        val storage = aShelfWithItsBook()
        val catalog = scanPlugins(Folders(storage), listOf("plugins"))
        val content = when (val selection = Selection.of(catalog.installed, PluginId.of("a"), listOf(InstalledDnd.definition))) {
            is Selection.Selected -> readContent(Folders(storage), catalog, selection, InstalledDnd.files, InstalledDnd.story)
            is Selection.Refused -> error("Refused: ${selection.findings}")
        }
        return when (content) {
            is Content.Read -> LibraryWords(content.library, content.tokens, content.portraits, content.roots.getValue(PluginId.of("a")), BookSections.under(Folders(storage), listOf("plugins")), content.classPictures, content.borrowingNone)
            is Content.Refused -> error("Refused: ${content.issues}")
        }
    }

    @Test
    fun `a condition opens its headings in its order, a moved one where it is now, and the one no heading has as written`() {
        // Given
        val expected = listOf("b/0002-dazed#lasting", "b/0002-dazed", "b/0009-gone")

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

    @Test
    fun `the installed game hands each run the sections of the books under every root`() {
        // Given: the book b's library under a second root, beside the plugins
        val storage = aShelfWithItsBook()
        storage.resolve("books").createDirectories()
        storage.resolve("plugins/library").moveTo(storage.resolve("books/library"))
        val handedOn = object : InstalledSystem<DndState, DndCheck, DndEncounter, DndFrame, DndEffect, DndPredicate, DndEvent, DndResume, DndEntry> by InstalledDnd {
            override fun bound(
                id: PluginId,
                adventure: Adventure<DndEffect, DndPredicate, DndCheck, DndEncounter>,
                content: Content.Read<DndEntry, DndEffect, DndPredicate, DndCheck, DndEncounter>,
                sections: BookSections,
            ): Bound<DndState, DndCheck, DndEncounter, DndFrame, DndEffect, DndPredicate, DndEvent, DndResume> =
                Bound.Refused(listOf(Issue("a", null, "${sections.resolve("b/0001-dazed")}")))
        }
        val expected = listOf(Issue("a", null, "b/0002-dazed"))

        // When
        val actual = when (val opened = installed(Folders(storage), listOf("plugins", "books"), handedOn).open(PluginId.of("a"))) {
            is Opened.Refused -> opened.issues
            is Opened.Ready -> emptyList()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero of a class is shown by the class's own picture in the books' art, and of a class it has none of by the rules' icon`() {
        // Given
        val words = wordsOfTheShelf()
        val expected = listOf("plugins/assets/b/fighter.webp", "plugins/rules/srd52/assets/wizard.webp")

        // When
        val actual = listOf("srd52:class/fighter", "srd52:class/wizard").map { words.classPicture(requireNotNull(ContentId.parse(it)), null)?.path?.value }

        // Then
        assertEquals(expected, actual)
    }
}
