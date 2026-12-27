package com.yonatankarp.reroll.headless

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.nio.file.Files
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The play command's arguments and how a run begins: what is refused before anything plays, a run that cannot start,
// a script that is not a list, a save taken up at the start, and a save kept with no name.
class PlayArgumentsTest {
    private val start = listOf("haunted-house", "--seed=bot-0", "--difficulty=normal")

    @Test
    fun `an option no one knows is refused and nothing plays`() {
        // Given
        val expected = Written("error: Unknown option --sed=1\n", 2)

        // When
        val actual = playShipped(listOf("haunted-house", "--sed=1"), emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that cannot start is written at step 0 with no screen`() {
        // Given
        val expected = listOf("version", "step", "command", "error") to 1

        // When
        val written = playShipped(listOf("no-such-adventure", "--seed=bot-0", "--script=-"), emptyList())
        val actual = written.lines.single().keys.toList() to written.code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a script file that is not a list is refused at step 1`() {
        // Given
        val script = Files.createTempFile("script", ".json").apply { writeText("""{"choose": 1}""") }
        val expected = listOf(null, "A script is a list of commands") to 1

        // When
        val written = playShipped(start + "--script=$script", emptyList())
        val actual = written.lines.map { (it["error"] as? JsonPrimitive)?.content } to written.code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready hero is picked by the words the view draws it in`() {
        // Given
        val script = Files.createTempFile("script", ".json").apply { writeText("""["Ready hero: Barbarian"]""") }
        val expected = listOf(null, null) to 0

        // When
        val written = playShipped(start + "--script=$script", emptyList())
        val actual = written.lines.map { (it["error"] as? JsonPrimitive)?.content } to written.code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save named at the start is taken up and its screen shown`() {
        // Given
        val saves = Files.createTempDirectory("saves")
        val kept = playShipped(start + "--script=-", listOf("1", """{"save": "kept"}"""), saves).lines.last()
        val expected = listOf(JsonObject(mapOf("load" to JsonPrimitive("kept"))), kept.screen.withNothingTold()) to 0

        // When
        val written = playShipped(listOf("haunted-house", "--load=kept", "--script=-"), emptyList(), saves)
        val actual = written.lines.single().let { listOf(it.getValue("command"), it.screen.withNothingTold()) } to written.code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run's autosave named at the start is taken up though as many runs as are kept were played since`() {
        // Given
        val saves = Files.createTempDirectory("saves")
        listOf("a", "b", "c", "d", "e").forEach { seed -> playShipped(listOf("haunted-house", "--seed=$seed", "--script=-"), emptyList(), saves) }
        val expected = listOf(null) to 0

        // When
        val written = playShipped(listOf("haunted-house", "--load=a-autosave", "--script=-"), emptyList(), saves)
        val actual = written.lines.map { (it["error"] as? JsonPrimitive)?.content } to written.code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save named at the start that is not there starts nothing`() {
        // Given
        val expected = listOf("There is no save gone") to 1

        // When
        val written = playShipped(listOf("haunted-house", "--load=gone", "--script=-"), emptyList())
        val actual = written.lines.map { it.getValue("error").let { error -> (error as JsonPrimitive).content } } to written.code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save kept in words with no name is named by the time`() {
        // Given
        val saves = Files.createTempDirectory("saves")
        playShipped(start, listOf("1", "save", "quit"), saves)
        val expected = true

        // When
        val listed = playShipped(start + "--script=-", listOf("""{"saves": true}"""), saves).lines.last().getValue("result").jsonArray
        val actual = listed.any { save -> (save.jsonObject["name"] as? JsonPrimitive)?.content.orEmpty().matches(Regex("""\d{4}-\d\d-\d\dT\d\d-\d\d-\d\d.*Z""")) }

        // Then
        assertEquals(expected, actual)
    }
}
