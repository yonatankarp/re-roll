package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.application.port.input.library.ShelvedBook
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals

// The books of the library: a rules plugin's own, shipped with the game, and the player's, each an index and its
// sections, read only inside the folder its root is placed in.
class FolderLibraryTest {
    @Test
    fun `a rules plugins library is a book shipped under its licence before the players own`() {
        // Given
        val storage = aStorage {
            book("plugins/rules/srd52/library", "System Reference Document 5.2.1", licence = "CC BY 4.0")
            book("plugins/library/handbook", "Player’s Handbook")
        }
        val expected = listOf(
            ShelvedBook.Opened(LibraryBook("srd52", "System Reference Document 5.2.1", "CC BY 4.0", listOf(PRONE))),
            ShelvedBook.Opened(LibraryBook("handbook", "Player’s Handbook", null, listOf(PRONE))),
        )

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("plugins")).books()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a licence the players own book names is not taken for a shipped one`() {
        // Given
        val storage = aStorage { book("books/library/homebrew", "Homebrew", licence = "CC BY 4.0") }
        val expected = listOf(ShelvedBook.Opened(LibraryBook("homebrew", "Homebrew", null, listOf(PRONE))))

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("books")).books()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin with no library ships no book`() {
        // Given
        val storage = aStorage { plugin("plugins/rules/core") }
        val expected = emptyList<ShelvedBook>()

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("plugins")).books()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book of a name already met is left out`() {
        // Given
        val storage = aStorage {
            book("plugins/rules/srd52/library", "System Reference Document 5.2.1", licence = "CC BY 4.0")
            book("books/library/srd52", "A copy")
        }
        val expected = listOf("System Reference Document 5.2.1")

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("plugins", "books")).books()
            .filterIsInstance<ShelvedBook.Opened>().map { it.book.title }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book that shares its name with a rules plugin shipping no library is kept, and its sections read`() = now {
        // Given
        val storage = aStorage {
            plugin("books/rules/lore")
            book("books/library/lore", "Lore")
        }
        val library = FolderLibrary(Folders(storage.folder), listOf("books"))
        val expected = listOf(mapOf("lore" to storage.folder.resolve("books/library/lore")), listOf("Lore"), "### Prone\n\nOn the ground.")

        // When
        val actual = listOf(library.folders(), library.books().filterIsInstance<ShelvedBook.Opened>().map { it.book.title }, library.section("lore", PRONE.file))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin with no library in the first root hides no book of its name in a later one`() {
        // Given
        val storage = aStorage {
            plugin("plugins/rules/lore")
            book("books/library/lore", "Lore")
        }
        val expected = mapOf("lore" to storage.folder.resolve("books/library/lore"))

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("plugins", "books")).folders()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin that ships a library is kept before the players book of its name in the same root`() {
        // Given
        val storage = aStorage {
            book("books/rules/lore/library", "Shipped Lore", licence = "CC BY 4.0")
            book("books/library/lore", "Player Lore")
        }
        val expected = mapOf("lore" to storage.folder.resolve("books/rules/lore/library"))

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("books")).folders()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of a players book under two roots the first roots copy is kept`() {
        // Given
        val storage = aStorage {
            book("plugins/library/hb", "First")
            book("books/library/hb", "Second")
        }
        val expected = mapOf("hb" to storage.folder.resolve("plugins/library/hb"))

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("plugins", "books")).folders()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book with no index cannot be opened`() {
        // Given
        val storage = aStorage { file("books/library/homebrew/0001-intro.md", "### Intro") }
        val expected = listOf(ShelvedBook.Unopened("homebrew", "It has no index.json."))

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("books")).books()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book whose index has no entries cannot be opened`() {
        // Given
        val storage = aStorage { file("books/library/homebrew/index.json", """{ "title": "Homebrew" }""") }
        val expected = listOf(ShelvedBook.Unopened("homebrew", "Its index.json has no title or no entries."))

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("books")).books()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an index that is not json is told with the readers own words`() {
        // Given
        val storage = aStorage { file("books/library/torn-tome/index.json", "{ not json") }
        val expected = true

        // When
        val told = FolderLibrary(Folders(storage.folder), listOf("books")).books().single()
        val actual = (told as? ShelvedBook.Unopened)?.why?.startsWith("Its index.json can't be read: ")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry with no heading or a file outside the book is no section`() {
        // Given
        val entries = """[
            { "path": [], "file": "0001-none.md" },
            { "path": ["Up"], "file": "../0002-up.md" },
            { "path": ["Hidden"], "file": ".hidden.md" },
            { "path": ["Prone"], "file": "0003-prone.md" }
        ]"""
        val storage = aStorage { file("books/library/homebrew/index.json", """{ "title": "Homebrew", "entries": $entries }""") }
        val expected = listOf(LibraryBook.Section(listOf("Prone"), "0003-prone.md"))

        // When
        val actual = (FolderLibrary(Folders(storage.folder), listOf("books")).books().single() as? ShelvedBook.Opened)?.book?.sections

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section is read from its books own folder`() = now {
        // Given
        val storage = aStorage { book("books/library/homebrew", "Homebrew") }
        val expected = "### Prone\n\nOn the ground."

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("books")).section("homebrew", PRONE.file)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section named out of its books folder is not read`() = now {
        // Given
        val storage = aStorage {
            book("books/library/homebrew", "Homebrew")
            file("books/library/secret.md", "not a section")
        }
        val expected = listOf<String?>(null, null, null)

        // When
        val library = FolderLibrary(Folders(storage.folder), listOf("books"))
        val actual = listOf(library.section("homebrew", "../secret.md"), library.section("homebrew", "sub/x.md"), library.section("gone", PRONE.file))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section at an anchor is its heading and what follows, its subsections kept, up to the next heading of its level`() = now {
        // Given
        val storage = aStorage {
            book("books/library/homebrew", "Homebrew")
            file("books/library/homebrew/0002-keep.md", "## Keep\n\nWalls.\n\n### Gate\n\nA door.\n\n#### Bars\n\nIron.\n\n### Hall\n\nLong.\n")
        }
        val expected = listOf("### Gate\n\nA door.\n\n#### Bars\n\nIron.", "### Hall\n\nLong.", null)

        // When
        val library = FolderLibrary(Folders(storage.folder), listOf("books"))
        val actual = listOf("gate", "hall", "cellar").map { library.section("homebrew", "0002-keep.md", it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section at an anchor keeps its read-aloud marks as written`() = now {
        // Given
        val storage = aStorage {
            book("books/library/homebrew", "Homebrew")
            file("books/library/homebrew/0002-keep.md", "## Keep\n\n> [!read-aloud]\n> Walls.\n\n### Gate\n\n> [!read-aloud]\n> A *door*.\n\n> Bars.\n\n## Yard\n")
        }
        val expected = "### Gate\n\n> [!read-aloud]\n> A *door*.\n\n> Bars."

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("books")).section("homebrew", "0002-keep.md", "gate")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a box fragment reads only that read-aloud box of its section, none of the DM text beside it`() = now {
        // Given
        val storage = aStorage {
            book("books/library/homebrew", "Homebrew")
            file("books/library/homebrew/0002-keep.md", KEEP)
        }
        val expected = "> [!read-aloud]\n> The bell tolls."

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("books")).section("homebrew", "0002-keep.md", "gate#box=2")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a box range reads its boxes from first to last, inclusive, and a whole file's boxes count from its top`() = now {
        // Given
        val storage = aStorage {
            book("books/library/homebrew", "Homebrew")
            file("books/library/homebrew/0002-keep.md", KEEP)
        }
        val expected = listOf(
            "> [!read-aloud]\n> The lantern gutters.\n\n> [!read-aloud]\n> The bell tolls.",
            "> [!read-aloud]\n> Walls loom.\n\n> [!read-aloud]\n> The lantern gutters.",
        )

        // When
        val library = FolderLibrary(Folders(storage.folder), listOf("books"))
        val actual = listOf(library.section("homebrew", "0002-keep.md", "gate#box=1-2"), library.section("homebrew", "0002-keep.md", "box=1-2"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section with no box fragment is read as before, its DM text and all`() = now {
        // Given
        val storage = aStorage {
            book("books/library/homebrew", "Homebrew")
            file("books/library/homebrew/0002-keep.md", KEEP)
        }
        val expected = "### Gate\n\nThe DM knows the gate is rusted.\n\n> [!read-aloud]\n> The lantern gutters.\n\n> A sidebar.\n\n" +
            "Rolls go here.\n\n> [!read-aloud]\n> The bell tolls."

        // When
        val actual = FolderLibrary(Folders(storage.folder), listOf("books")).section("homebrew", "0002-keep.md", "gate")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a malformed box fragment, or one past the sections last box, reads nothing`() = now {
        // Given
        val storage = aStorage {
            book("books/library/homebrew", "Homebrew")
            file("books/library/homebrew/0002-keep.md", KEEP)
        }
        val expected = listOf<String?>(null, null, null, null, null, null)

        // When
        val library = FolderLibrary(Folders(storage.folder), listOf("books"))
        val actual = listOf("gate#box=0", "gate#box=2-1", "gate#box=x", "gate#box=", "gate#box=3", "gate#box=2-3")
            .map { library.section("homebrew", "0002-keep.md", it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a notes fragment reads its section without its read-aloud boxes, a sidebar kept, at an anchor or in a whole file`() = now {
        // Given
        val storage = aStorage {
            book("books/library/homebrew", "Homebrew")
            file("books/library/homebrew/0002-keep.md", KEEP)
        }
        val gate = "### Gate\n\nThe DM knows the gate is rusted.\n\n\n> A sidebar.\n\nRolls go here."
        val expected = listOf(gate, "## Keep\n\n\n$gate\n\n\n## Yard")

        // When
        val library = FolderLibrary(Folders(storage.folder), listOf("books"))
        val actual = listOf("gate#notes", "notes").map { library.section("homebrew", "0002-keep.md", it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the notes of a section that prints only read-aloud boxes, or that the file does not hold, read nothing`() = now {
        // Given
        val storage = aStorage {
            book("books/library/homebrew", "Homebrew")
            file("books/library/homebrew/0002-keep.md", KEEP)
        }
        val expected = listOf<String?>(null, null)

        // When
        val library = FolderLibrary(Folders(storage.folder), listOf("books"))
        val actual = listOf("yard#notes", "cellar#notes").map { library.section("homebrew", "0002-keep.md", it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the players books are read from the folder their root is placed in`() {
        // Given
        val shipped = aStorage { book("plugins/rules/srd52/library", "System Reference Document 5.2.1", licence = "CC BY 4.0") }
        val player = aStorage { book("library/handbook", "Player’s Handbook") }
        val expected = mapOf("srd52" to shipped.folder.resolve("plugins/rules/srd52/library"), "handbook" to player.folder.resolve("library/handbook"))

        // When
        val actual = FolderLibrary(Folders(shipped.folder, mapOf("books" to player.folder)), listOf("plugins", "books")).folders()

        // Then
        assertEquals(expected, actual)
    }
}

/** A made-up file: a box above Gate, then under it DM text, two read-aloud boxes, a sidebar between them and a rule. */
private const val KEEP = "## Keep\n\n> [!read-aloud]\n> Walls loom.\n\n### Gate\n\nThe DM knows the gate is rusted.\n\n" +
    "> [!read-aloud]\n> The lantern gutters.\n\n> A sidebar.\n\nRolls go here.\n\n> [!read-aloud]\n> The bell tolls.\n\n## Yard\n\n> [!read-aloud]\n> Grass.\n"

/** The one section every made-up book holds. */
private val PRONE = LibraryBook.Section(listOf("Rules Glossary", "Prone"), "0001-prone.md")

/** A book of the library in [at], titled [title], given under [licence] where its index names one, holding [PRONE]. */
private fun Storage.book(at: String, title: String, licence: String? = null) {
    val named = licence?.let { """"licence": "$it", """ }.orEmpty()
    file("$at/index.json", """{ "title": "$title", $named"entries": [{ "path": ["Rules Glossary", "Prone"], "file": "${PRONE.file}" }] }""")
    file("$at/${PRONE.file}", "### Prone\n\nOn the ground.")
}

// Runs a block that never waits to its end.
private fun now(block: suspend () -> Unit) {
    var ended: Result<Unit>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { ended = it })
    checkNotNull(ended).getOrThrow()
}
