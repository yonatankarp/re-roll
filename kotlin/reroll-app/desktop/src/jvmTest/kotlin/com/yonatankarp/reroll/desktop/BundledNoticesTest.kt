package com.yonatankarp.reroll.desktop

import java.nio.file.Files
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// What the installers carry beside the game: the third-party notices, whose licences ask to go with it, and the Kotlin
// game's own list of the libraries it is built from.
class BundledNoticesTest {
    @Test
    fun `the installers carry the repository's third-party notices as they stand`() {
        // Given
        val expected = repository.resolve(NOTICES).readText()

        // When
        val actual = bundled.resolve(NOTICES).readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the installers carry the game's third-party libraries as they stand`() {
        // Given
        val expected = repository.resolve(KOTLIN).resolve(LIBRARIES).readText()

        // When
        val actual = bundled.resolve(LIBRARIES).readText()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the notices the installers carry list every narration clip they carry`() {
        // Given
        val expected = bundled.resolve(ADVENTURES).listDirectoryEntries().map { it.resolve(NARRATION) }.filter { it.isDirectory() }
            .flatMap { folder -> Files.walk(folder).use { it.toList() }.filter { it.isRegularFile() && it.name != INDEX } }
            .map { "$ADVENTURES/${bundled.resolve(ADVENTURES).relativize(it).invariantSeparatorsPathString}" }
            .sorted()

        // When
        val actual = bundled.resolve(NOTICES).readText().substringAfter(NARRATED).substringBefore("\n## ").lines()
            .filter { it.startsWith("| $ADVENTURES/") }.map { it.removePrefix("| ").substringBefore(" |") }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val ADVENTURES = "plugins/adventures"
        const val NARRATION = "narration"
        const val INDEX = "index.yaml"
        const val NARRATED = "## Recorded narration"
        const val NOTICES = "THIRD_PARTY_NOTICES.md"
        const val LIBRARIES = "THIRD_PARTY_LIBRARIES.md"
        const val KOTLIN = "kotlin"
    }
}
