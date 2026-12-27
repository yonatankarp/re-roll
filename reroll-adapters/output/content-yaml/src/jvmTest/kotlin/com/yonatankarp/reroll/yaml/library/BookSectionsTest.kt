package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// Where each heading an entry names is now in the books under the roots: through its book's record of section ids,
// aliases included, so a section a re-save moved still opens; and nowhere where no record leads it.
class BookSectionsTest {
    @Test
    fun `a heading leads to itself, to its alias, and through its file's alias with its anchor`() {
        // Given
        val sections = aStorage { aHandbookSavedAgain() }.sections()
        val asked = listOf("hb/0002-gloom#night-words", "hb/0001-gloom", "hb/0001-gloom#night-words")
        val expected = listOf("hb/0002-gloom#night-words", "hb/0002-gloom", "hb/0002-gloom#night-words")

        // When
        val actual = asked.map(sections::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading no record leads to a heading of leads nowhere`() {
        // Given
        val sections = aStorage { aHandbookSavedAgain() }.sections()
        val asked = listOf("hb/0009-gone", "hb/0001-gloom#attic", "xb/0002-gloom", "hb", "0002-gloom")
        val expected = listOf<String?>(null, null, null, null, null)

        // When
        val actual = asked.map(sections::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book whose record cannot be read has no section, and the other books' still lead`() {
        // Given
        val sections = aStorage {
            aHandbookSavedAgain()
            file("books/library/ob/0001-murk.md", "## Murk\n")
            file("books/library/ob/ids.json", "{ not json")
        }.sections()
        val asked = listOf("ob/0001-murk", "hb/0001-gloom")
        val expected = listOf(null, "hb/0002-gloom")

        // When
        val actual = asked.map(sections::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book whose record the storage will not let be read has no section, never an error, and the other books' still lead`() {
        // Given
        val storage = aStorage {
            aHandbookSavedAgain()
            file("books/library/ob/0001-murk.md", "## Murk\n")
            file("books/library/ob/ids.json", """{"ids": ["0001-murk"], "aliases": {}}""")
        }
        check(storage.folder.resolve("books/library/ob/ids.json").toFile().setReadable(false))
        val asked = listOf("ob/0001-murk", "hb/0001-gloom")
        val expected = listOf(null, "hb/0002-gloom")

        // When
        val actual = asked.map(storage.sections()::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book with no record has no section`() {
        // Given
        val sections = aStorage { file("books/library/ob/0001-murk.md", "## Murk\n") }.sections()
        val expected = null

        // When
        val actual = sections.resolve("ob/0001-murk")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record is read from the root that holds its book`() {
        // Given
        val sections = aStorage {
            file("plugins/library/sb/0002-dawn.md", "## Dawn\n")
            file("plugins/library/sb/ids.json", """{"ids": ["0002-dawn"], "aliases": {"0001-dawn": "0002-dawn"}}""")
            aHandbookSavedAgain()
        }.sections()
        val asked = listOf("sb/0001-dawn", "hb/0001-gloom")
        val expected = listOf("sb/0002-dawn", "hb/0002-gloom")

        // When
        val actual = asked.map(sections::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book under two roots is led by the later root's record`() {
        // Given
        val sections = aStorage {
            file("plugins/library/hb/0001-gloom.md", "## Gloom\n")
            file("plugins/library/hb/ids.json", """{"ids": ["0001-gloom"], "aliases": {}}""")
            aHandbookSavedAgain()
        }.sections()
        val expected = "hb/0002-gloom"

        // When
        val actual = sections.resolve("hb/0001-gloom")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section's heading is the one its file prints for its id, read from the library whose record leads it`() {
        // Given
        val sections = aStorage {
            file("plugins/library/hb/0002-gloom.md", "## Daylight\n### Noon\n")
            file("plugins/library/hb/ids.json", """{"ids": ["0002-gloom", "0002-gloom#noon"], "aliases": {}}""")
            aHandbookSavedAgain()
        }.sections()
        val asked = listOf("hb/0002-gloom", "hb/0002-gloom#night-words", "hb/0002-gloom#attic", "hb/0003-none", "ob/0001-murk")
        val expected = listOf("Gloom", "Night Words", null, null, null)

        // When
        val actual = asked.map(sections::heading)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a box or notes fragment at a links end is kept where the heading leads, and its heading is the one before the fragment`() {
        // Given
        val sections = aStorage { aHandbookSavedAgain() }.sections()
        val asked = listOf("hb/0001-gloom#night-words#box=2", "hb/0001-gloom#box=1-3", "hb/0001-gloom#night-words#notes", "hb/0001-gloom#notes")
        val expected = listOf(
            listOf("hb/0002-gloom#night-words#box=2", "Night Words"),
            listOf("hb/0002-gloom#box=1-3", "Gloom"),
            listOf("hb/0002-gloom#night-words#notes", "Night Words"),
            listOf("hb/0002-gloom#notes", "Gloom"),
        )

        // When
        val actual = asked.map { link -> sections.resolve(link).let { listOf(it, it?.let(sections::heading)) } }

        // Then
        assertEquals(expected, actual)
    }

    private fun Storage.sections(): BookSections = BookSections.under(Folders(folder), listOf("plugins", "books"))

    // A handbook whose Gloom section moved from file 0001 to 0002, with its record of section ids saying so.
    private fun Storage.aHandbookSavedAgain() {
        file("books/library/hb/0002-gloom.md", "## Gloom\n### Night Words\n")
        file("books/library/hb/ids.json", """{"ids": ["0002-gloom", "0002-gloom#night-words"], "aliases": {"0001-gloom": "0002-gloom"}}""")
    }
}
