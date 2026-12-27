package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.narration.narratedTexts
import com.yonatankarp.reroll.tools.narration.readNarrationIndex
import com.yonatankarp.reroll.tools.narration.runNarrate
import com.yonatankarp.reroll.yaml.adventure.textHash
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

// The shipped adventures, copied, so the tool runs on what ships and changes nothing in the repository.
@OptIn(ExperimentalPathApi::class)
class ShippedNarrationTest {
    private val shipped = Path.of(System.getProperty("user.dir")).toAbsolutePath().let { generateSequence(it) { p -> p.parent } }
        .first { it.resolve("plugins/adventures").toFile().isDirectory }.resolve("plugins/adventures")

    private val adventures = listOf("haunted-house", "goblin-ambush")

    /** A copy of a shipped [adventure] in a repository of its own, and what its narration folder holds. */
    private class Copy(val adventure: String, val repository: Path, val root: Path) {
        val folder: Path = root.resolve("narration")
        fun index() = readNarrationIndex(folder.resolve("index.yaml"))
        fun oggs() = folder.resolve("af_heart").listDirectoryEntries("*.ogg").associate { it.name to it.readBytes().toList() }
        fun textsTheGameLooksUp() = narratedTexts(root).map { it.text }
    }

    private class Run(val code: Int, val said: List<String>)

    private fun copyOf(adventure: String): Copy {
        val repository = createTempDirectory("shipped")
        val root = repository.resolve("plugins/adventures/$adventure").also { it.parent.createDirectories() }
        shipped.resolve(adventure).copyToRecursively(root, followLinks = false)
        return Copy(adventure, repository, root)
    }

    private fun narrated(copy: Copy): Run {
        val said = mutableListOf<String>()
        val nothingRead = { _: String, _: String -> fail("Nothing is read again") }
        val code = runNarrate(listOf(copy.adventure), copy.repository, nothingRead, { _, _ -> fail("Nothing is encoded") }, said::add, said::add)
        return Run(code, said)
    }

    @Test
    fun `none of the shipped adventures' Ogg clips is read again`() {
        // Given
        val copies = adventures.map(::copyOf)
        val expected = mapOf(
            "haunted-house" to listOf("haunted-house, af_heart: 0 to read, 7 unchanged, 0 stale", "7 already made as Ogg Opus, listed now"),
            "goblin-ambush" to listOf("goblin-ambush, af_heart: 0 to read, 6 unchanged, 0 stale", "6 already made as Ogg Opus, listed now"),
        )
        val expectedCodes = adventures.associateWith { 0 }

        // When
        val runs = copies.associate { it.adventure to narrated(it) }
        val actual = runs.mapValues { (_, run) -> run.said.take(2) }
        val actualCodes = runs.mapValues { (_, run) -> run.code }

        // Then
        assertEquals(expectedCodes, actualCodes)
        assertEquals(expected, actual)
    }

    @Test
    fun `each is listed under the name the game looks its reading up by, with its mp3's length`() {
        // Given
        val copies = adventures.map(::copyOf)
        val expected = copies.associate { copy ->
            val mp3s = copy.index()
            copy.adventure to copy.textsTheGameLooksUp().map { textHash(it) }.associate { hash ->
                "af_heart/$hash.ogg" to mp3s.getValue("af_heart/$hash.mp3").seconds
            }
        }

        // When
        copies.forEach { narrated(it) }
        val actual = copies.associate { copy -> copy.adventure to copy.index().filterKeys { it.endsWith(".ogg") }.mapValues { it.value.seconds } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `their bytes and the mp3 entries are left as they were`() {
        // Given
        val copies = adventures.map(::copyOf)
        val expectedOgg = copies.associate { it.adventure to it.oggs() }
        val expectedMp3s = copies.associate { it.adventure to it.index() }

        // When
        copies.forEach { narrated(it) }
        val actualOgg = copies.associate { it.adventure to it.oggs() }
        val actualMp3s = copies.associate { copy -> copy.adventure to copy.index().filterKeys { it.endsWith(".mp3") } }

        // Then
        assertEquals(expectedOgg, actualOgg)
        assertEquals(expectedMp3s, actualMp3s)
    }
}
