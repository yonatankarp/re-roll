package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.model.LlamaClient
import com.yonatankarp.reroll.importer.model.ModelClient
import com.yonatankarp.reroll.importer.model.ModelFailure
import com.yonatankarp.reroll.importer.model.ModelRequest
import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The draft command with no encodings: a model asked for each spell no reviewed spell lends to, its answer checked as
// an encoding written ahead of time is, then reviewed against the spell's text in plain English.
class ModelDraftCommandTest {
    private val encodings = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/encodings")
    private val fixtures = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/model-draft")

    // A folder holding the rules plugin `fixture` (two classes and four reviewed spells) and an empty books folder.
    private fun aShelf(): File {
        val root = createTempDirectory("draft").toFile()
        encodings.resolve("plugins").copyRecursively(root.resolve("plugins"))
        root.resolve("books").mkdirs()
        return root
    }

    // What a run told, and the files it left in the book's drafts folder, by name.
    private class Drafted(val code: Int, val out: String, val err: String, val files: Map<String, String>)

    private fun draft(shelf: File, model: (String, Boolean) -> ModelClient, vararg args: String): Drafted {
        val out = StringBuilder()
        val err = StringBuilder()
        val books = shelf.resolve("books")
        val code = ImportCommandLine(out, err, model = model).run(
            listOf("draft", "--books", books.path, "--plugin", "ember-spells", "--kind", "spells", "--requires", "fixture") +
                listOf("--input", encodings.resolve("ember-spells.txt").path) + args,
        )
        return Drafted(code, out.toString(), err.toString(), filesIn(books.resolve("import/ember-spells/spells")))
    }

    private fun filesIn(folder: File): Map<String, String> = folder.listFiles().orEmpty().sortedBy { it.name }.associate { it.name to it.readText() }

    // A request as the fixtures record it, its schema named by its first property.
    private fun told(request: ModelRequest) = Value.Mapping(
        listOf(
            "system" to Value.Text(request.system),
            "prompt" to Value.Text(request.prompt),
            "schema" to Value.Text(((request.schema as? Value.Mapping)?.get("properties") as? Value.Mapping)?.entries?.first()?.first.orEmpty()),
            "maxTokens" to Value.Number(request.maxTokens.toDouble()),
            "temperature" to Value.Number(request.temperature),
            "seed" to Value.Number(request.seed.toDouble()),
        ),
    )

    @Test
    fun `each spell is drafted from the model's first answer that passes its checks and review`() {
        // Given
        val shelf = aShelf()
        val report = fixtures.resolve("drafted.out.txt").readText().replace("Report: books/", "Report: ${shelf.resolve("books").path}/")
        val expected = Triple(0, report, filesIn(fixtures.resolve("drafted")))

        // When
        val model = ScriptedModel(fixtures.resolve("answers.json"))
        val drafted = draft(shelf, { _, _ -> model })
        val actual = Triple(drafted.code, drafted.out, drafted.files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the model is asked for each spell from its facts and each answer that encodes something reviewed in plain english`() {
        // Given
        val model = ScriptedModel(fixtures.resolve("answers.json"))
        val expected = fixtures.resolve("requests.json").readText()

        // When
        draft(aShelf(), { _, _ -> model })
        val actual = jsonText(Value.Sequence(model.requests.map(::told))) + "\n"

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the model is asked at the server named and allowed off this machine only when told`() {
        // Given
        val asked = mutableListOf<Pair<String, Boolean>>()
        val model = ScriptedModel(fixtures.resolve("answers.json"))
        val expected = listOf("http://127.0.0.1:8181" to false, "http://10.0.0.2:8181" to true)

        // When
        draft(aShelf(), { server, remote -> model.also { asked += server to remote } })
        draft(aShelf(), { server, remote -> ScriptedModel(fixtures.resolve("answers.json")).also { asked += server to remote } }, "--server", "http://10.0.0.2:8181", "--allow-remote")
        val actual = asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a server off this machine and a model that cannot be asked are told with exit 1`() {
        // Given
        val unreachable = ModelClient { throw ModelFailure("llama-server at http://127.0.0.1:8181 can't be reached: refused") }
        val expected = listOf(
            1 to "http://10.0.0.2:8181 isn't on this machine; pass --allow-remote to send book text there\n",
            1 to "llama-server at http://127.0.0.1:8181 can't be reached: refused\n",
        )

        // When
        val actual = listOf(
            draft(aShelf(), ::LlamaClient, "--server", "http://10.0.0.2:8181"),
            draft(aShelf(), { _, _ -> unreachable }),
        ).map { it.code to it.err }

        // Then
        assertEquals(expected, actual)
    }
}
