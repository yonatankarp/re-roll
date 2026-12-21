package com.yonatankarp.reroll.headless

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import java.nio.file.Files
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The play command under --script: a JSON command a line from the input, each step written back as one JSON line with
// the black-box screen the player then sees, its command as written, and what went wrong where something did.
class PlayScriptTest {
    private val haunted = recordedDndCase("haunted-house", "smart-normal-bot-0")
    private val start = listOf("haunted-house", "--seed=bot-0", "--difficulty=normal")

    @Test
    fun `a scripted game of the haunted house shows every recorded screen to its ending`() {
        // Given
        val expected = haunted.steps.map { it.recordedScreen } to 0

        // When
        val written = playShipped(start + "--script=-", haunted.scriptLines)
        val actual = written.lines.map { it.screen } to written.code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the opening line echoes the start with the seed and the settings it was given`() {
        // Given
        val expected = haunted.steps.first().getValue("command")

        // When
        val actual = playShipped(start + "--script=-", emptyList()).lines.first().getValue("command")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line that is not json is refused with its text and the screen as it stands and play goes on`() {
        // Given
        val notJson = "not json"
        val expected = Refused(listOf("version", "step", "command", "error", "screen"), JsonPrimitive(1), JsonPrimitive(notJson), haunted.steps[0].recordedScreen.withNothingTold(), haunted.steps[1].recordedScreen, 1)

        // When
        val written = playShipped(start + "--script=-", listOf(notJson) + haunted.scriptLines.take(1))
        val actual = written.refused()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a command of no known kind is refused with the json written and play goes on`() {
        // Given
        val unknown = """{"bad":1}"""
        val expected = Refused(listOf("version", "step", "command", "error", "screen"), JsonPrimitive(1), Json.parseToJsonElement(unknown), haunted.steps[0].recordedScreen.withNothingTold(), haunted.steps[1].recordedScreen, 1)

        // When
        val written = playShipped(start + "--script=-", listOf(unknown) + haunted.scriptLines.take(1))
        val actual = written.refused()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a script file stops at its first command refused`() {
        // Given
        val script = Files.createTempFile("script", ".json").apply { writeText("""["no such choice", "srd52:pregen/wizard"]""") }
        val expected = listOf(null, "\"no such choice\" isn't one of the choices on screen") to 1

        // When
        val written = playShipped(start + "--script=$script", emptyList())
        val actual = written.lines.map { (it["error"] as? JsonPrimitive)?.content } to written.code

        // Then
        assertEquals(expected, actual)
    }

    /** A refused step's keys, step, command and screen, the screen of the step after it, and the exit code. */
    private data class Refused(val keys: List<String>, val step: Any?, val command: Any?, val screen: Any?, val next: Any?, val code: Int)

    private fun Written.refused(): Refused {
        val refused = lines[1]
        return Refused(refused.keys.toList(), refused["step"], refused["command"], refused.screen, lines[2].screen, code)
    }
}
