package com.yonatankarp.reroll.importer.draft

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Entries parsed from a book's page, written as drafts.
class ImportParsedTest {
    private val page = "<html><body><p>An invented page.</p></body></html>"
    private val expectedDrafts = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/drafts/ashfall-bestiary/monsters")

    private fun filesOf(folder: File): Map<String, String> =
        folder.listFiles().orEmpty().sortedBy { it.name }.associate { it.name to it.readText() }

    // Each draft is known by the page's hash; one that only tells its rules is text only; a value placed twice is
    // anchored.
    @Test
    fun `each entry the system accepts is written as a draft`() {
        // Given
        val books = createTempDirectory("books").toFile()
        val expected = filesOf(expectedDrafts)

        // When
        importParsed(books, BestiarySystem(), "ashfall-bestiary", "monsters", page)
        val actual = filesOf(books.resolve("import/ashfall-bestiary/monsters"))

        // Then
        assertEquals(expected, actual)
    }

    // A page saved with Windows line ends is the same page: its drafts are the same bytes.
    @Test
    fun `a page saved with other line ends gives the same drafts`() {
        // Given
        val lines = listOf("<html>", "<body>", "<p>An invented page.</p>", "</body>", "</html>")
        val unix = createTempDirectory("books").toFile()
        val windows = createTempDirectory("books").toFile()
        importParsed(unix, BestiarySystem(), "ashfall-bestiary", "monsters", lines.joinToString("\n"))
        val expected = filesOf(unix.resolve("import/ashfall-bestiary/monsters"))

        // When
        importParsed(windows, BestiarySystem(), "ashfall-bestiary", "monsters", lines.joinToString("\r\n"))
        val actual = filesOf(windows.resolve("import/ashfall-bestiary/monsters"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slug met again is a duplicate before it is checked and rejected entries and unsafe slugs are invalid`() {
        // Given
        val expected = ParsedSummary(written = 3, invalid = listOf("ash-crawler", "Bad Slug"), duplicates = listOf("cinder-hound"), notAutomated = 4)

        // When
        val actual = importParsed(createTempDirectory("books").toFile(), BestiarySystem(), "ashfall-bestiary", "monsters", page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unsafe plugin id or folder and a folder with no parser are refused`() {
        // Given
        val books = createTempDirectory("books").toFile()
        val expected = listOf(
            "Invalid plugin id: \"Ashfall\"",
            "Invalid content folder: \"Monsters\"",
            "System fixture can't parse \"spells\" yet",
        )

        // When
        val actual = listOf("Ashfall" to "monsters", "ashfall-bestiary" to "Monsters", "ashfall-bestiary" to "spells").map { (plugin, folder) ->
            assertFailsWith<IllegalArgumentException> { importParsed(books, BestiarySystem(), plugin, folder, "") }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
