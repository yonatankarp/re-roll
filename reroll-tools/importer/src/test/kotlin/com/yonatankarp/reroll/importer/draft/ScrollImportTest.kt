package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's scrolls drafted by an import kind: reviewed scrolls reused, encodings checked, a run taken up where it stopped.
class ScrollImportTest {
    private val fixtures = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/scrolls")

    private val book = listOf(
        "Fire Ward: A ward of flame.",
        "Frost Ward: A ward of ice.",
        "Gust: A breath of wind.",
        "Stone Skin:",
        "Thunderous Clap: Strikes 3 foes.",
        "Gust: Again.",
        "Mist: A veil.",
    ).joinToString("\n")

    // Fire Ward reviewed in the rules the book requires and again in the rules those require, after them.
    private val reviewed = mapOf(
        "shelf:scroll/fire-ward" to aReviewedFireWard("shelf:scroll/fire-ward", "partial"),
        "older:scroll/fire-ward" to aReviewedFireWard("older:scroll/fire-ward", "full"),
    )

    private fun aReviewedFireWard(id: String, automation: String) = Value.Mapping(
        listOf("id" to Value.Text(id), "text" to Value.Text("A ward of flame."), "automation" to Value.Text(automation)),
    )

    private val encodings = mapOf(
        "frost-ward" to Value.Mapping(listOf("power" to Value.Number(3.0))),
        "gust" to Value.Mapping(listOf("power" to Value.Text("high"))),
    )

    private fun draftTheBook(books: File, text: String = book) = importSource(
        SourceRequest(
            books, ScrollSystem(), "tome", "scrolls", text, listOf("shelf:scroll/fire-ward", "shelf:scroll/ember", "older:scroll/fire-ward"),
            reviewed::get, encodings, AnsweringModel(emptyList()), { _, _ -> },
        ),
    )

    private fun filesIn(folder: File): Map<String, String> = folder.listFiles().orEmpty().sortedBy { it.name }.associate { it.name to it.readText() }

    @Test
    fun `each scroll is drafted from the first reviewed scroll its id names its encoding or its text with a report`() {
        // Given
        val books = createTempDirectory("books").toFile()
        val expected = fixtures.resolve("drafted.summary.json").readText() to filesIn(fixtures.resolve("drafted"))

        // When
        val summary = draftTheBook(books)
        val actual = told(summary) to filesIn(books.resolve("import/tome/scrolls"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a draft with no notes or notes that are not all text is made again though its text has not changed`() {
        // Given
        val books = createTempDirectory("books").toFile()
        draftTheBook(books)
        val drafts = books.resolve("import/tome/scrolls")
        drafts.resolve("frost-ward.yaml").apply { writeText(readText().replace("notes: []\n", "")) }
        drafts.resolve("mist.yaml").apply { writeText(readText().replace("notes: []", "notes:\n  - 1")) }
        val expected = fixtures.resolve("redrafted.summary.json").readText() to fixtures.resolve("redrafted.report.md").readText()

        // When
        val summary = draftTheBook(books)
        val actual = told(summary) to drafts.resolve("report.md").readText()

        // Then
        assertEquals(expected, actual)
    }

    // Run again over drafts made from the same text, the step changes no file, its report the run's that made them.
    @Test
    fun `run again over its own drafts every file is left byte for byte`() {
        // Given
        val books = createTempDirectory("books").toFile()
        draftTheBook(books)
        val drafts = books.resolve("import/tome/scrolls")
        val expected = filesIn(drafts)

        // When
        draftTheBook(books)
        val actual = filesIn(drafts)

        // Then
        assertEquals(expected, actual)
    }

    // The book saved again with Windows line ends is the same text: its drafts are already done.
    @Test
    fun `the book saved with other line ends finds its drafts already done`() {
        // Given
        val books = createTempDirectory("books").toFile()
        draftTheBook(books)
        val drafts = books.resolve("import/tome/scrolls")
        val expected = filesIn(drafts)

        // When
        draftTheBook(books, book.replace("\n", "\r\n"))
        val actual = filesIn(drafts)

        // Then
        assertEquals(expected, actual)
    }

    // A report gone is written again though every draft is already done.
    @Test
    fun `a report gone is written again though every draft is already done`() {
        // Given
        val books = createTempDirectory("books").toFile()
        draftTheBook(books)
        val report = books.resolve("import/tome/scrolls/report.md").apply { delete() }

        // When
        draftTheBook(books)

        // Then
        assertEquals(true, report.isFile)
    }
}
