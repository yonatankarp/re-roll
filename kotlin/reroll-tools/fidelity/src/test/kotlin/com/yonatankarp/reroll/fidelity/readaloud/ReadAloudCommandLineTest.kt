package com.yonatankarp.reroll.fidelity.readaloud

import java.nio.file.Files
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// What the read-aloud filler's command line fills, tells and refuses.
class ReadAloudCommandLineTest {
    private val folder = Files.createTempDirectory("read-aloud").also {
        it.resolve("book.html").writeText(SAVED_PAGE)
        it.resolve("scenes.yaml").writeText(SCENES)
        it.resolve("map.json").writeText("""{"a": {"heading": "First", "boxes": [1]}, "c": {"heading": "Next", "boxes": [0]}}""")
        it.resolve("unknown.json").writeText("""{"missing": {"heading": "Next", "boxes": [0]}}""")
    }

    @Test
    fun `the scenes file is filled in place and only a count is told`() {
        // Given
        val told = StringBuilder()
        val expected = Triple(0, "Filled 2 scenes in scenes.yaml\n", fillScenes(SAVED_PAGE, SCENES, FIRST_AND_NEXT))

        // When
        val code = ReadAloudCommandLine(folder, told, StringBuilder()).run(listOf("book.html", "scenes.yaml", "map.json"))
        val actual = Triple(code, told.toString(), folder.resolve("scenes.yaml").readText())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map naming a scene the file has not is told exits 1 and leaves the file`() {
        // Given
        val told = StringBuilder()
        val expected = Triple(1, "Unknown scenes in the map: missing\n", SCENES)

        // When
        val code = ReadAloudCommandLine(folder, StringBuilder(), told).run(listOf("book.html", "scenes.yaml", "unknown.json"))
        val actual = Triple(code, told.toString(), folder.resolve("scenes.yaml").readText())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `too few arguments are told how it is used and exit 2`() {
        // Given
        val told = StringBuilder()
        val expected = 2 to "Usage: readAloud <book.html> <scenes.yaml> <map.json>\n"

        // When
        val code = ReadAloudCommandLine(folder, StringBuilder(), told).run(listOf("book.html", "scenes.yaml"))
        val actual = code to told.toString()

        // Then
        assertEquals(expected, actual)
    }
}
