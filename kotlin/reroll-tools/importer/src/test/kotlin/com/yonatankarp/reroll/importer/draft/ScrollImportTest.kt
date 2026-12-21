package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.json.jsonText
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

    private fun draftTheBook(books: File) = importSource(
        SourceRequest(
            books, ScrollSystem(), "tome", "scrolls", book, listOf("shelf:scroll/fire-ward", "shelf:scroll/ember", "older:scroll/fire-ward"),
            reviewed::get, encodings, { _, _ -> },
        ),
    )

    private fun told(summary: SourceSummary): String {
        fun count(number: Int) = Value.Number(number.toDouble())
        fun names(names: List<String>) = Value.Sequence(names.map(Value::Text))
        return jsonText(
            Value.Mapping(
                listOf(
                    "total" to count(summary.total), "written" to count(summary.written), "encoded" to count(summary.encoded),
                    "reused" to count(summary.reused), "textOnly" to count(summary.textOnly),
                    "skippedAlreadyDone" to count(summary.skippedAlreadyDone), "unparsed" to names(summary.unparsed),
                    "invalid" to names(summary.invalid), "duplicates" to names(summary.duplicates),
                ),
            ),
        ) + "\n"
    }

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
}
