package com.yonatankarp.reroll.headless

import java.nio.file.Path
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The recorder rewrites the cases whose recordings differ from a fresh one, stamped with the commit they are recorded
// at, leaves the rest as they are, and removes what the corpus does not list; its check writes nothing and fails on any
// case that would change.
class RecordBlackBoxProgramTest {
    /** What a run of the recorder over [folder] told, on each stream, and its exit code. */
    private data class Ran(val out: List<String>, val err: List<String>, val code: Int)

    private fun Path.recorded(vararg args: String): Ran {
        val out = mutableListOf<String>()
        val err = mutableListOf<String>()
        val code = recordBlackBox(repository, args.toList() + "--cases=$this", { STAMP }, { out += it }, { err += it })
        return Ran(out, err, code)
    }

    /** The case's recording kept with its second step, the answer by label, showing another scene. */
    private fun Path.madeStale(path: String) {
        case(path).writeText(case(path).readText().replace("Arrows hiss out of the pines", "Arrows fly out of the pines"))
    }

    @Test
    fun `a check of cases recorded as kept passes`() {
        // Given
        val folder = aCasesFolder("answer-by-label", "act")
        val expected = Ran(listOf("2 cases, 5 screens, checked"), emptyList(), 0)

        // When
        val actual = folder.recorded("--check")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check tells the line a stale recording differs from and fails`() {
        // Given
        val folder = aCasesFolder("answer-by-label", "act").apply { madeStale(goblinAmbush("answer-by-label")) }
        val expected = Ran(listOf("drift ${goblinAmbush("answer-by-label")}: differs from line 11", "2 cases, 5 screens, checked"), emptyList(), 1)

        // When
        val actual = folder.recorded("--check")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check tells a stale recording of the same size as a fresh one and fails`() {
        // Given
        val folder = aCasesFolder("answer-by-label", "act").apply {
            case(goblinAmbush("answer-by-label")).writeText(case(goblinAmbush("answer-by-label")).readText().replace("Arrows hiss out of the pines", "Arrows sing out of the pines"))
        }
        val expected = Ran(listOf("drift ${goblinAmbush("answer-by-label")}: differs from line 11", "2 cases, 5 screens, checked"), emptyList(), 1)

        // When
        val actual = folder.recorded("--check")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a case that cannot be recorded fails the recording when nothing else would change`() {
        // Given
        val folder = aCasesFolder("act").apply {
            resolve("corpus.json").writeText(resolve("corpus.json").readText().replace("\"goblin-ambush\"", "\"lost-road\""))
            case(goblinAmbush("act")).deleteIfExists()
        }
        val expected = 1 to 1

        // When
        val ran = folder.recorded()
        val actual = ran.code to ran.err.count { it.startsWith("d6/lost-road/act.json: its start stopped") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check changes no file`() {
        // Given
        val folder = aCasesFolder("answer-by-label").apply { madeStale(goblinAmbush("answer-by-label")) }
        val expected = folder.case(goblinAmbush("answer-by-label")).readText()

        // When
        folder.recorded("--check")
        val actual = folder.case(goblinAmbush("answer-by-label")).readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check tells a case file the corpus does not list and fails`() {
        // Given
        val folder = aCasesFolder("act").apply { case(goblinAmbush("restart")).writeText(keptRecording(goblinAmbush("restart"))) }
        val expected = Ran(listOf("drift ${goblinAmbush("restart")}: not in the corpus", "1 cases, 2 screens, checked"), emptyList(), 1)

        // When
        val actual = folder.recorded("--check")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `recording a stale case writes it afresh stamped with the commit it is recorded at`() {
        // Given
        val folder = aCasesFolder("answer-by-label").apply { madeStale(goblinAmbush("answer-by-label")) }
        val kept = keptRecording(goblinAmbush("answer-by-label"))
        val expected = kept.replace(""""recordedAt": "${STAMP_KEPT}"""", """"recordedAt": "$STAMP"""")

        // When
        folder.recorded()
        val actual = folder.case(goblinAmbush("answer-by-label")).readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `recording tells each case recorded afresh`() {
        // Given
        val folder = aCasesFolder("answer-by-label", "act").apply { madeStale(goblinAmbush("answer-by-label")) }
        val expected = Ran(listOf("recorded ${goblinAmbush("answer-by-label")} afresh", "2 cases, 5 screens, 1 recorded afresh"), emptyList(), 0)

        // When
        val actual = folder.recorded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `recording leaves a case that records the same as it was with its stamp`() {
        // Given
        val folder = aCasesFolder("act")
        val expected = keptRecording(goblinAmbush("act"))

        // When
        folder.recorded()
        val actual = folder.case(goblinAmbush("act")).readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `recording a case with no recording yet writes it stamped with the commit it is recorded at`() {
        // Given
        val folder = aCasesFolder("act").apply { case(goblinAmbush("act")).toFile().delete() }
        val expected = keptRecording(goblinAmbush("act")).replace(""""recordedAt": "${STAMP_KEPT}"""", """"recordedAt": "$STAMP"""")

        // When
        folder.recorded()
        val actual = folder.case(goblinAmbush("act")).readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `recording removes a case file the corpus does not list`() {
        // Given
        val folder = aCasesFolder("act").apply { case(goblinAmbush("restart")).writeText(keptRecording(goblinAmbush("restart"))) }
        val expected = false

        // When
        folder.recorded()
        val actual = folder.case(goblinAmbush("restart")).exists()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a case whose start is refused is told and fails`() {
        // Given
        val folder = aCasesFolder("act").apply {
            resolve("corpus.json").writeText(resolve("corpus.json").readText().replace("\"goblin-ambush\"", "\"lost-road\""))
        }
        val expected = 1 to 1

        // When
        val ran = folder.recorded("--check")
        val actual = ran.code to ran.err.count { it.startsWith("d6/lost-road/act.json: its start stopped") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option it does not know is refused and nothing is recorded`() {
        // Given
        val folder = aCasesFolder("answer-by-label").apply { madeStale(goblinAmbush("answer-by-label")) }
        val stale = folder.case(goblinAmbush("answer-by-label")).readText()
        val expected = 2 to stale

        // When
        val code = folder.recorded("--all").code
        val actual = code to folder.case(goblinAmbush("answer-by-label")).readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a corpus that cannot be read is refused and nothing is recorded`() {
        // Given
        val folder = aCasesFolder("act").apply { resolve("corpus.json").writeText("""{"contract": "blackbox/2", "cases": []}""") }
        val expected = Ran(emptyList(), listOf("The corpus in $folder cannot be read: The corpus is written under blackbox/2, not blackbox/1"), 2)

        // When
        val actual = folder.recorded()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val STAMP = "0123456789abcdef0123456789abcdef01234567"

        /** The commit the kept d6 cases say they were recorded at. */
        const val STAMP_KEPT = "eed5d3a204e3dc468beb8ae2642551f78d5ddae4"
    }
}
