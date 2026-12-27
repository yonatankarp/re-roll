package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.model.LlamaClient
import com.yonatankarp.reroll.importer.model.ModelClient
import com.yonatankarp.reroll.importer.model.ModelFailure
import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The evaluation of the model's drafting: the spells the rules encode by hand and a sample of the others drafted by
// the model, each spell encoded by hand compared with its draft field by field, and the time a spell took.
class EvalCommandTest {
    private val fixtures = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/eval")

    // A folder holding the rules plugin `srd52` (two classes and the eight spells encoded by hand), an empty books
    // folder and the spell text where the evaluation reads it.
    private fun aShelf(): File {
        val root = createTempDirectory("eval").toFile()
        fixtures.resolve("plugins").copyRecursively(root.resolve("plugins"))
        root.resolve("books").mkdirs()
        fixtures.resolve("srd-spells.txt").copyTo(root.resolve("out/import-eval/srd-spells.txt"))
        return root
    }

    // A clock read when the drafting starts and when it ends, in milliseconds.
    private fun aClock(started: Long, ended: Long): () -> Long {
        val readings = ArrayDeque(listOf(started, ended).map { it * NANOS_IN_A_MILLISECOND })
        return { readings.removeFirst() }
    }

    // What a run told and the report it wrote.
    private data class Evaluated(val code: Int, val out: String, val err: String, val report: String?)

    private fun evaluate(shelf: File, model: (String, Boolean) -> ModelClient, clock: () -> Long, vararg args: String): Evaluated {
        val out = StringBuilder()
        val err = StringBuilder()
        val output = shelf.resolve("out/import-eval")
        val code = ImportCommandLine(out, err, model = model, clock = clock).run(
            listOf("eval", "--books", shelf.resolve("books").path, "--output", output.path) + args,
        )
        return Evaluated(code, out.toString(), err.toString(), output.resolve("report.md").takeIf { it.isFile }?.readText())
    }

    // What the fixtures record of a run: its exit, its output with the report's path where the run wrote it, nothing on
    // the error stream, and its report.
    private fun recordedRun(name: String, shelf: File) = Evaluated(
        0,
        fixtures.resolve("$name.out.txt").readText().replace("Report: out/import-eval/", "Report: ${shelf.resolve("out/import-eval").path}/"),
        "",
        fixtures.resolve("$name.report.md").readText(),
    )

    @Test
    fun `two spells are sampled by the evaluation's seed and each spell encoded by hand is compared with its draft`() {
        // Given
        val shelf = aShelf()
        val expected = recordedRun("sampled", shelf)

        // When
        val actual = evaluate(shelf, { _, _ -> ScriptedModel(fixtures.resolve("sampled.answers.json")) }, aClock(1000, 9451000), "--sample", "2")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the model is asked for the spells encoded by hand and the sampled ones only`() {
        // Given
        val model = ScriptedModel(fixtures.resolve("sampled.answers.json"))
        val expected = fixtures.resolve("sampled.requests.json").readText()

        // When
        evaluate(aShelf(), { _, _ -> model }, aClock(1000, 9451000), "--sample", "2")
        val actual = jsonText(Value.Sequence(model.requests.map(::recorded))) + "\n"

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sample larger than the spells not encoded by hand takes every one of them`() {
        // Given
        val shelf = aShelf()
        val model = ScriptedModel(fixtures.resolve("default.answers.json"))
        val expected = recordedRun("default", shelf) to fixtures.resolve("default.requests.json").readText()

        // When
        val run = evaluate(shelf, { _, _ -> model }, aClock(250, 27750))
        val actual = run to jsonText(Value.Sequence(model.requests.map(::recorded))) + "\n"

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every spell is listed when all are asked for and a draft already made is read as edited since`() {
        // Given
        val shelf = aShelf()
        evaluate(shelf, { _, _ -> ScriptedModel(fixtures.resolve("default.answers.json")) }, aClock(250, 27750))
        // Its cost and what a success saves left out, and its text on two lines.
        fixtures.resolve("edited-fireball.yaml").copyTo(shelf.resolve("out/import-eval/verified-drafts/srd-eval/spells/fireball.yaml"), overwrite = true)
        val model = ScriptedModel(fixtures.resolve("everything.answers.json"))
        val expected = recordedRun("everything", shelf) to emptyList<Value>()

        // When
        val run = evaluate(shelf, { _, _ -> model }, aClock(0, 1500), "--all")
        val actual = run to model.requests.map(::recorded)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the model is asked at the server named and allowed off this machine only when told`() {
        // Given
        val asked = mutableListOf<Pair<String, Boolean>>()
        val expected = listOf("http://127.0.0.1:8181" to false, "http://10.0.0.2:8181" to true)

        // When
        listOf(emptyList(), listOf("--server", "http://10.0.0.2:8181", "--allow-remote")).forEach { args ->
            val model = ScriptedModel(fixtures.resolve("sampled.answers.json"))
            evaluate(aShelf(), { server, remote -> model.also { asked += server to remote } }, aClock(0, 0), "--sample", "2", *args.toTypedArray())
        }
        val actual = asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sample that is no count of spells is refused with the usage`() {
        // Given
        val expected = listOf(2, 2)

        // When
        val actual = listOf("many", "-1").map { evaluate(aShelf(), { _, _ -> ScriptedModel(fixtures.resolve("sampled.answers.json")) }, aClock(0, 0), "--sample", it).code }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell text that cannot be read, a server off this machine and a model that cannot be asked are told with exit 1`() {
        // Given
        val missing = aShelf().also { it.resolve("out/import-eval/srd-spells.txt").delete() }
        val unreachable = ModelClient { throw ModelFailure("llama-server at http://127.0.0.1:8181 can't be reached: refused") }
        val expected = listOf(
            1 to "Can't read ${missing.resolve("out/import-eval/srd-spells.txt").path}\n",
            1 to "http://10.0.0.2:8181 isn't on this machine; pass --allow-remote to send book text there\n",
            1 to "llama-server at http://127.0.0.1:8181 can't be reached: refused\n",
        )

        // When
        val actual = listOf(
            evaluate(missing, ::LlamaClient, aClock(0, 0)),
            evaluate(aShelf(), ::LlamaClient, aClock(0, 0), "--server", "http://10.0.0.2:8181"),
            evaluate(aShelf(), { _, _ -> unreachable }, aClock(0, 0)),
        ).map { it.code to it.err }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rules missing a spell encoded by hand are refused before the model is asked`() {
        // Given
        val shelf = aShelf()
        val spells = shelf.resolve("plugins/rules/srd52/spells/core.yaml")
        spells.writeText(spells.readText().substringBefore("- id: srd52:spell/shield"))
        val model = ScriptedModel(fixtures.resolve("sampled.answers.json"))
        val expected = Triple(1, "[srd52] no spell srd52:spell/shield to compare with\n", 0)

        // When
        val run = evaluate(shelf, { _, _ -> model }, aClock(0, 0))
        val actual = Triple(run.code, run.err, model.requests.size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spell text is read from the file named by --input`() {
        // Given
        val shelf = aShelf()
        val elsewhere = shelf.resolve("made-up-spells.txt")
        shelf.resolve("out/import-eval/srd-spells.txt").renameTo(elsewhere)
        val expected = recordedRun("sampled", shelf)

        // When
        val actual = evaluate(shelf, { _, _ -> ScriptedModel(fixtures.resolve("sampled.answers.json")) }, aClock(1000, 9451000), "--sample", "2", "--input", elsewhere.path)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spells encoded by hand are read from the rules named by --requires`() {
        // Given
        val shelf = aShelf()
        val rules = shelf.resolve("plugins/rules/made-up-rules")
        shelf.resolve("plugins/rules/srd52").renameTo(rules)
        rules.walk().filter { it.isFile }.forEach { it.writeText(it.readText().replace("srd52", "made-up-rules")) }
        val expected = recordedRun("sampled", shelf)

        // When
        val actual = evaluate(shelf, { _, _ -> ScriptedModel(fixtures.resolve("sampled.answers.json")) }, aClock(1000, 9451000), "--sample", "2", "--requires", "made-up-rules")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sample of none drafts the spells encoded by hand only, the spell unreadable overall not run`() {
        // Given
        val shelf = aShelf()
        val expected = recordedRun("none", shelf)

        // When
        val actual = evaluate(shelf, { _, _ -> ScriptedModel(fixtures.resolve("none.answers.json")) }, aClock(500, 4500), "--sample", "0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a draft edited to leave out its automation and its damage's type is listed with the automation told as undefined and the type as null`() {
        // Given
        val shelf = aShelf()
        evaluate(shelf, { _, _ -> ScriptedModel(fixtures.resolve("default.answers.json")) }, aClock(250, 27750))
        // Its automation left out and its damage's type null.
        fixtures.resolve("edited-ember-dart.yaml").copyTo(shelf.resolve("out/import-eval/verified-drafts/srd-eval/spells/ember-dart.yaml"), overwrite = true)
        val expected = listOf(
            "### Ember Dart: undefined",
            "`{\"cost\":[\"action\",\"slot\"],\"targeting\":\"creatures\",\"count\":1,\"side\":\"enemy\",\"resolution\":\"save\",\"damage\":[\"2d6 null\"],\"ability\":\"dex\",\"onSuccessDamage\":\"half\",\"effects\":[]}`",
            "Game: Affects 1 enemy creature(s) within 60 feet. Each target makes one Dexterity saving throw. On a failure: 2d6 null damage. On a success: half damage.",
        )

        // When
        val report = evaluate(shelf, { _, _ -> ScriptedModel(fixtures.resolve("everything.answers.json")) }, aClock(0, 1500), "--all").report.orEmpty().lines()
        val actual = report.dropWhile { !it.startsWith("### Ember Dart:") }.filter { it.startsWith("### Ember Dart") || it.startsWith("`") || it.startsWith("Game:") }.take(3)

        // Then
        assertEquals(expected, actual)
    }
}

private const val NANOS_IN_A_MILLISECOND = 1_000_000L
