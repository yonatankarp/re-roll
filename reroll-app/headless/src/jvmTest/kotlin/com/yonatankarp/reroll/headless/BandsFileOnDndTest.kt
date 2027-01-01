package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.DND_PLUGINS
import kotlin.io.path.createTempFile
import kotlin.io.path.deleteExisting
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The D&D bot's `--check` holding the shipped adventures to the bands of a bands file read from the repository, in
// place of the bands set, as a books checkout keeps its adventures' bands beside them.
class BandsFileOnDndTest {
    @Test
    fun `the bands of the file named are played in its order in place of those set`() {
        // Given
        val out = mutableListOf<String>()
        val expected = listOf(
            "Seeds after bot, endings not avoided",
            "ok   haunted-house story: 0.0% defeats (band 0-5%), 0 failures",
            "FAIL haunted-house hard: 0.0% defeats (band 50-100%), 0 failures",
        ) to 1

        // When
        val code = dndBot(repository, DND_PLUGINS, listOf("5", "--check", "--rests", "--bands=$BANDS_FILE"), out::add) { out += "err $it" }
        val actual = out.toList() to code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bands path that names a folder and no file is refused and nothing is played`() {
        // Given
        val out = mutableListOf<String>()
        val expected = listOf("err No bands file can be read at testing/bot/bands") to 2

        // When
        val code = dndBot(repository, DND_PLUGINS, listOf("5", "--check", "--bands=testing/bot/bands"), out::add) { out += "err $it" }
        val actual = out.toList() to code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a band whose difficulty d&d does not offer is refused by its place and nothing is played`() {
        // Given
        val file = createTempFile("bands", ".json").apply {
            writeText("""[{"adventure": "haunted-house", "difficulty": "bogus", "low": 0, "high": 5}]""")
        }
        val out = mutableListOf<String>()
        val expected = listOf("err $file: Band 1: bogus is not a difficulty of haunted-house; the difficulties are story, normal, hard") to 2

        // When
        val code = dndBot(repository, DND_PLUGINS, listOf("5", "--check", "--bands=$file"), out::add) { out += "err $it" }
        val actual = out.toList() to code
        file.deleteExisting()

        // Then
        assertEquals(expected, actual)
    }
}

/** A bands file for the haunted house, story within its rate and hard held above it. */
private const val BANDS_FILE = "testing/bot/bands/haunted-house.json"
