package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.json.jsonValue
import com.yonatankarp.reroll.importer.model.ModelClient
import com.yonatankarp.reroll.importer.model.ModelFailure
import com.yonatankarp.reroll.importer.model.ModelRequest
import com.yonatankarp.reroll.importer.model.ModelResponse
import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A book's scrolls drafted with no encodings: a model asked for each scroll no reviewed scroll lends to, its answers
// checked and reviewed, three attempts each, the problems of one told to the next.
class ModelImportTest {
    private val fixtures = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/scrolls-model")

    private val book = listOf(
        "Fire Ward: A ward of flame.",
        "Frost Ward: A ward of ice.",
        "Gust: A breath of wind.",
        "Stone Skin:",
        "Thunderous Clap: Strikes 3 foes.",
        "Gust: Again.",
        "Mist: A veil.",
    ).joinToString("\n")

    private val aReviewedFireWard = Value.Mapping(
        listOf("id" to Value.Text("shelf:scroll/fire-ward"), "text" to Value.Text("A ward of flame."), "automation" to Value.Text("partial")),
    )

    // The model's answers in turn: an answer whose review is not JSON, then one passed; one cut off, one not JSON and
    // one the check rejects; one passed for a scroll the reader refuses; one whose review finds a problem, one whose
    // review is cut off, and one with no power, which is not reviewed.
    private fun theModelsAnswers(): List<ModelResponse> {
        val answers = jsonValue(fixtures.resolve("answers.json").readText()) as? Value.Sequence
        return answers?.items.orEmpty().filterIsInstance<Value.Mapping>().map { answer ->
            fun text(name: String) = (answer[name] as? Value.Text)?.text.orEmpty()
            ModelResponse(text("text"), text("finishReason"))
        }
    }

    private fun draftTheBook(books: File, model: ModelClient) = importSource(
        SourceRequest(
            books, ScrollSystem(), "tome", "scrolls", book, listOf("shelf:scroll/fire-ward"),
            mapOf("shelf:scroll/fire-ward" to aReviewedFireWard)::get, null, model, { _, _ -> },
        ),
    )

    private fun filesIn(folder: File): Map<String, String> = folder.listFiles().orEmpty().sortedBy { it.name }.associate { it.name to it.readText() }

    private fun told(request: ModelRequest) = Value.Mapping(
        listOf(
            "system" to Value.Text(request.system),
            "prompt" to Value.Text(request.prompt),
            "schema" to request.schema,
            "maxTokens" to Value.Number(request.maxTokens.toDouble()),
            "temperature" to Value.Number(request.temperature),
            "seed" to Value.Number(request.seed.toDouble()),
        ),
    )

    @Test
    fun `each scroll is drafted from the model's first answer passed or told rejected after three attempts`() {
        // Given
        val books = createTempDirectory("books").toFile()
        val expected = fixtures.resolve("summary.json").readText() to filesIn(fixtures.resolve("drafted"))

        // When
        val summary = draftTheBook(books, AnsweringModel(theModelsAnswers()))
        val actual = told(summary) to filesIn(books.resolve("import/tome/scrolls"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the model is asked from the next seed each attempt with the last answer's problems and each review from the same seed`() {
        // Given
        val model = AnsweringModel(theModelsAnswers())
        val expected = fixtures.resolve("requests.json").readText()

        // When
        draftTheBook(createTempDirectory("books").toFile(), model)
        val actual = jsonText(Value.Sequence(model.requests.map(::told))) + "\n"

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a model that cannot be asked stops the run with what went wrong`() {
        // Given
        val unreachable = ModelClient { throw ModelFailure("llama-server at http://127.0.0.1:8181 can't be reached") }
        val expected = "llama-server at http://127.0.0.1:8181 can't be reached"

        // When
        val actual = assertFailsWith<ModelFailure> { draftTheBook(createTempDirectory("books").toFile(), unreachable) }.message

        // Then
        assertEquals(expected, actual)
    }
}
