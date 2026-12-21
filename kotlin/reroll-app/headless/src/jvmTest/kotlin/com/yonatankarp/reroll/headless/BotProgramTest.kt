package com.yonatankarp.reroll.headless

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readLines
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the bot's program wrote to its output and its error stream, line by line, and the [code] it exited with. */
private data class Ran(val out: List<String>, val err: List<String>, val code: Int)

/** The bot's program run with [args] as it is run by hand, from the repository's folder, in a process of its own. */
private fun ranAsAProgram(vararg args: String): Ran {
    val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
    val out = Files.createTempFile("out", ".txt")
    val err = Files.createTempFile("err", ".txt")
    val code = ProcessBuilder(java, "-cp", System.getProperty("java.class.path"), "com.yonatankarp.reroll.headless.BotKt", *args)
        .directory(repository.toFile()).redirectOutput(out.toFile()).redirectError(err.toFile())
        // Java notes these on the error stream ("Picked up ..."): a sandbox or IDE that sets them would fail the test.
        .apply { environment().keys.removeAll(listOf("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS")) }
        .start().waitFor()
    return Ran(out.readLines(), err.readLines(), code)
}

// The bot's program over the d6 packs: its report goes to the output, a refusal to the error stream.
class BotProgramTest {
    @Test
    fun `the program reports the runs on its output as the old bot did and exits with nought`() {
        // Given
        val expected = Ran(
            listOf(
                "goblin-ambush: 10 runs", "  Final scenes: {\"safe-road\":6,\"village\":4}", "  Party defeats: 0",
                "  Unvisited scenes: none", "  Failures: 0",
            ),
            emptyList(),
            0,
        )

        // When
        val actual = ranAsAProgram("10", "goblin-ambush", "--seed-prefix=night")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the program refuses an option of the D&D bot on its error stream and exits with two`() {
        // Given
        val expected = Ran(emptyList(), listOf("--avoid-endings is not played yet: no session tells which choices end the adventure as the dice fall"), 2)

        // When
        val actual = ranAsAProgram("1", "--avoid-endings")

        // Then
        assertEquals(expected, actual)
    }
}
