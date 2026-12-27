package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.BOOKS
import com.yonatankarp.reroll.installed.DND_PLUGINS
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The check of the D&D plugins passes unless it finds something broken, telling and counting what is not played yet,
// and checks nothing when a root would read outside the storage.
class CheckPackProgramTest {
    @Test
    fun `a storage with nothing to find passes and says so`() {
        // Given
        val storage = aStorage()
        val expected = Checked(listOf("Checked 0 plugins: none", "0 issues", "0 not played yet: none", NONE_LEFT_OUT, NO_BOOKS), emptyList(), 0)

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content not played yet is told and counted and passes`() {
        // Given
        val storage = aStorage().apply {
            resolve("$BOOKS/worlds/lore").createDirectories()
            resolve("$BOOKS/worlds/lore/plugin.yaml").writeText("id: lore\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n")
            resolve("$BOOKS/worlds/lore/places").createDirectories()
            resolve("$BOOKS/worlds/lore/places/coast.yaml").writeText("")
        }
        val expected = Checked(
            listOf("Checked 0 plugins: none", "0 issues", "1 not played yet: 1 content folders of kinds not played", NONE_LEFT_OUT, NO_BOOKS),
            listOf("[lore] $BOOKS/worlds/lore/places: content of this kind is not played yet, so it is checked only for its shape"),
            0,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a broken plugin is told and does not pass`() {
        // Given
        val storage = aStorage().apply {
            resolve("$DND_PLUGINS/rules/bad").createDirectories()
            resolve("$DND_PLUGINS/rules/bad/plugin.yaml").writeText("id: bad\n")
        }
        val expected = Checked(
            listOf("Checked 0 plugins: none", "1 issues", "0 not played yet: none", NONE_LEFT_OUT, NO_BOOKS),
            listOf("[bad] $DND_PLUGINS/rules/bad/plugin.yaml: kind: must be one of \"rules\", \"adventure\", \"world\""),
            1,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `books linked from outside the storage are told, not read, and the check does not pass`() {
        // Given
        val elsewhere = Files.createTempDirectory("elsewhere").toRealPath().apply {
            resolve("worlds/lore").createDirectories()
            resolve("worlds/lore/plugin.yaml").writeText("id: lore\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n")
        }
        val storage = aStorage().apply { resolve(BOOKS).createSymbolicLinkPointingTo(elsewhere) }
        val expected = Checked(
            listOf("Checked 0 plugins: none", "3 issues", "0 not played yet: none", NONE_LEFT_OUT, NO_BOOKS),
            listOf(
                "books is a link outside this folder and is not read; clone it in instead (cp -c -R)",
                "[lore] $BOOKS/worlds/lore/plugin.yaml: cannot read: path escapes storage root: $BOOKS/worlds/lore/plugin.yaml",
                "[lore] $BOOKS/worlds/lore/plugin.yaml: missing, expected a map",
            ),
            1,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book whose library and manifest are accounted for passes with their counts`() {
        // Given
        val storage = aStorage().aBook(heading = "Chapter 1: Intro", rule = "is: structural")
        val expected = Checked(
            listOf(
                "Checked 0 plugins: none", "0 issues", "0 not played yet: none", NONE_LEFT_OUT,
                "Library coverage, 1 books, 1 headings: 0 linked, 1 structural, 0 missing",
                "  handbook: 1 headings: 0 linked, 1 structural, 0 missing",
                "Missing by kind: none",
                "Manifest handbook: 1 items: 0 linked, 1 structural, 0 not played, 0 missing, 0 unmapped",
            ),
            emptyList(),
            0,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a library heading and a manifest item that name no entity are told and do not pass`() {
        // Given
        val storage = aStorage().aBook(heading = "Gloom", rule = "is: spell")
        val expected = Checked(
            listOf("Checked 0 plugins: none", "2 issues", "0 not played yet: none", NONE_LEFT_OUT),
            listOf(
                "Library coverage, 1 books, 1 headings: 0 linked, 0 structural, 1 missing",
                "  handbook: 1 headings: 0 linked, 0 structural, 1 missing (unclassified 1)",
                "Missing by kind: unclassified 1",
                "Manifest handbook: 1 items: 0 linked, 0 structural, 0 not played, 1 missing, 0 unmapped",
                "  missing spell: Gloom (heading handbook-1, in Gloom)",
            ),
            1,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book with no coverage file leaves its headings unclassified, counted, and does not pass`() {
        // Given
        val storage = aStorage().apply {
            resolve("$BOOKS/library/handbook").createDirectories()
            resolve("$BOOKS/library/handbook/0001-intro.md").writeText("# Gloom\n")
        }
        val expected = Checked(
            listOf("Checked 0 plugins: none", "1 issues", "0 not played yet: none", NONE_LEFT_OUT),
            listOf(
                "Library coverage, 1 books, 1 headings: 0 linked, 0 structural, 1 missing",
                "  handbook: 1 headings: 0 linked, 0 structural, 1 missing (unclassified 1)",
                "Missing by kind: unclassified 1",
            ),
            1,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a coverage file that writes a top-level key twice is told by both checks, counted, and does not pass`() {
        // Given
        val storage = aStorage().aBook(heading = "Chapter 1: Intro", rule = "is: structural")
            .apply { resolve(COVERAGE).writeText("manifest:\n  rules:\n    - { is: structural }\nmanifest:\n  rules: []\n") }
        val unreadable = "[handbook] $COVERAGE: cannot read: the key \"manifest\" is written twice in one map"
        val expected = Checked(
            listOf("Checked 0 plugins: none", "2 issues", "0 not played yet: none", NONE_LEFT_OUT),
            listOf(unreadable) + STRUCTURAL_INTRO + unreadable,
            1,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a coverage file that writes a nested key twice is told, counted, and does not pass`() {
        // Given
        val storage = aStorage().aBook(heading = "Chapter 1: Intro", rule = "is: structural")
            .apply { resolve(COVERAGE).writeText("manifest:\n  rules:\n    - { is: structural, is: spell }\n") }
        val unreadable = "[handbook] $COVERAGE: cannot read: the key \"is\" is written twice in one map"
        val expected = Checked(
            listOf("Checked 0 plugins: none", "2 issues", "0 not played yet: none", NONE_LEFT_OUT),
            listOf(unreadable) + STRUCTURAL_INTRO + unreadable,
            1,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a coverage file that is no YAML document is told, counted, and does not pass`() {
        // Given
        val storage = aStorage().aBook(heading = "Chapter 1: Intro", rule = "is: structural")
            .apply { resolve(COVERAGE).writeText("manifest: [\n") }

        // When
        val actual = storage.checkPack(written = null)

        // Then
        val unreadable = actual.err.filter { it.startsWith("[handbook] $COVERAGE: cannot read: ") }
        assertEquals(Triple("2 issues", 2, 1), Triple(actual.out[1], unreadable.size, actual.code))
    }

    @Test
    fun `a coverage file that cannot be opened is told, counted, and does not pass`() {
        // Given
        val elsewhere = Files.createTempFile("coverage", ".yaml").toRealPath().apply { writeText("manifest:\n  rules: []\n") }
        val storage = aStorage().aBook(heading = "Chapter 1: Intro", rule = "is: structural")
            .apply { resolve(COVERAGE).also(Files::delete).createSymbolicLinkPointingTo(elsewhere) }
        val unreadable = "[handbook] $COVERAGE: cannot read: path escapes storage root: $COVERAGE"
        val expected = Checked(
            listOf("Checked 0 plugins: none", "2 issues", "0 not played yet: none", NONE_LEFT_OUT),
            listOf(unreadable) + STRUCTURAL_INTRO + unreadable,
            1,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a coverage file whose rules are misshapen is told by both checks, counted, and does not pass`() {
        // Given
        val storage = aStorage().aBook(heading = "Chapter 1: Intro", rule = "is: structural")
            .apply { resolve(COVERAGE).writeText("edition: [2024]\nmanifest:\n  rules:\n    - { is: structural }\n") }

        // When
        val actual = storage.checkPack(written = null)

        // Then
        val told = actual.err.filter { it.startsWith("[handbook] $COVERAGE: edition") }
        assertEquals(Triple("2 issues", 2, 1), Triple(actual.out[1], told.size, actual.code))
    }

    @Test
    fun `a book whose library is missing is told, counted, and does not pass`() {
        // Given
        val storage = aStorage().aBook(heading = "Chapter 1: Intro", rule = "is: structural")
            .apply { resolve("$BOOKS/library/handbook").toFile().deleteRecursively() }

        // When
        val actual = storage.checkPack(written = null)

        // Then
        val missing = "[handbook] $COVERAGE: no library: $BOOKS/library/handbook holds no Markdown file"
        assertEquals(Triple("1 issues", true, 1), Triple(actual.out[1], missing in actual.err, actual.code))
    }

    @Test
    fun `a manifest that is no YAML document is told, counted, and does not pass`() {
        // Given
        val storage = aStorage().aBook(heading = "Chapter 1: Intro", rule = "is: structural")
            .apply { resolve("$BOOKS/coverage/handbook.manifest.yaml").writeText("items:\n  - { id: a, id: b }\n") }
        val expected = Checked(
            listOf(
                "Checked 0 plugins: none", "1 issues", "0 not played yet: none", NONE_LEFT_OUT,
                "Library coverage, 1 books, 1 headings: 0 linked, 1 structural, 0 missing",
                "  handbook: 1 headings: 0 linked, 1 structural, 0 missing",
                "Missing by kind: none",
            ),
            listOf("[handbook] $BOOKS/coverage/handbook.manifest.yaml: cannot read: the key \"id\" is written twice in one map"),
            1,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a root that would read outside the storage checks nothing`() {
        // Given
        val storage = aStorage()
        val expected = Checked(emptyList(), listOf("path escapes storage root: ../elsewhere/rules"), 2)

        // When
        val actual = storage.checkPack(written = "../elsewhere")

        // Then
        assertEquals(expected, actual)
    }
}

/** What the check says when no run leaves a save action out at assembly. */
private const val NONE_LEFT_OUT = "Left out at assembly (unmarked spell-named save and sure actions): 0"

/** The handbook's coverage file. */
private const val COVERAGE = "$BOOKS/coverage/handbook.yaml"

/** What library coverage says of the handbook's one heading, Chapter 1: Intro, which is structural with no rules. */
private val STRUCTURAL_INTRO = listOf(
    "Library coverage, 1 books, 1 headings: 0 linked, 1 structural, 0 missing",
    "  handbook: 1 headings: 0 linked, 1 structural, 0 missing",
    "Missing by kind: none",
)

/** What the check says when the roots hold no book's library. */
private const val NO_BOOKS = "Library coverage: no books"

/**
 * This storage with a book, the handbook, whose library is one [heading] and whose manifest lists that heading, read by
 * its one manifest [rule].
 */
private fun Path.aBook(heading: String, rule: String): Path = apply {
    resolve("$BOOKS/library/handbook").createDirectories()
    resolve("$BOOKS/library/handbook/0001-intro.md").writeText("# $heading\n")
    resolve("$BOOKS/coverage").createDirectories()
    resolve("$BOOKS/coverage/handbook.yaml").writeText("manifest:\n  rules:\n    - { $rule }\n")
    resolve("$BOOKS/coverage/handbook.manifest.yaml")
        .writeText("source: handbook.html\nitems:\n  - { id: handbook-1, what: heading, path: [\"$heading\"], name: \"$heading\", level: 1 }\n")
}

/** What the check wrote to its two streams and the exit code it gave. */
private data class Checked(val out: List<String>, val err: List<String>, val code: Int)

/** A storage whose plugins hold nothing. */
private fun aStorage(): Path = Files.createTempDirectory("storage").toRealPath().also { it.resolve(DND_PLUGINS).createDirectories() }

/** The check of the plugins under this storage's roots, or the roots [written] in their place. */
private fun Path.checkPack(written: String?): Checked {
    val out = mutableListOf<String>()
    val err = mutableListOf<String>()
    val code = checkPack(this, written, out::add, err::add)
    return Checked(out, err, code)
}
