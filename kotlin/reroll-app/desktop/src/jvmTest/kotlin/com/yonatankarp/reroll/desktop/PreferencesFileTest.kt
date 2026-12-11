package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.preferences.Preferences
import org.junit.jupiter.api.Timeout
import java.nio.file.Files
import kotlin.io.path.createDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeBytes
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

@Timeout(60)
class PreferencesFileTest {
    private val folder = Files.createTempDirectory("preferences")
    private val chosen = Preferences(TextSize.Larger, SoundSettings(volume = 0.4f, narration = true), Preferences.Window(1024, 700))

    @Test
    fun `preferences written are read back the next time the game is played`() {
        // Given
        PreferencesFile(folder.resolve("preferences.txt")).write(chosen)
        val expected = chosen

        // When
        val actual = PreferencesFile(folder.resolve("preferences.txt")).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no preferences kept yet are the games own`() {
        // Given
        val expected = Preferences()

        // When
        val actual = PreferencesFile(folder.resolve("preferences.txt")).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damaged file of preferences is the games own`() {
        // Given
        folder.resolve("preferences.txt").writeBytes(byteArrayOf(-1, -2, 0, 61, 61, 10, -128))
        val expected = Preferences()

        // When
        val actual = PreferencesFile(folder.resolve("preferences.txt")).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `preferences are written into a folder not made yet and leave nothing else beside them`() {
        // Given
        val file = PreferencesFile(folder.resolve("Re-roll/preferences.txt"))
        val expected = listOf(folder.resolve("Re-roll/preferences.txt"))

        // When
        file.write(chosen)
        file.write(chosen.copy(textSize = TextSize.Huge))
        val actual = folder.resolve("Re-roll").listDirectoryEntries()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `preferences where a folder full of other things stands are neither written nor read and the game plays on`() {
        // Given
        folder.resolve("taken/kept").createDirectories()
        val file = PreferencesFile(folder.resolve("taken"))
        val expected = Preferences()

        // When
        file.write(chosen)
        val actual = file.read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `preferences written where a folder full of other things stands leave nothing beside it`() {
        // Given
        folder.resolve("taken/kept").createDirectories()
        val file = PreferencesFile(folder.resolve("taken"))
        val expected = listOf(folder.resolve("taken"))

        // When
        file.write(chosen)
        val actual = folder.listDirectoryEntries()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `preferences read while others are written are always the old or the new, never none or half of one`() {
        // Given
        val path = folder.resolve("preferences.txt")
        val file = PreferencesFile(path)
        val larger = chosen.copy(textSize = TextSize.Huge)
        file.write(chosen)
        val expected = emptySet<Preferences>() to false

        // When
        val writing = thread { repeat(WRITES) { file.write(if (it % 2 == 0) larger else chosen) } }
        val read = mutableSetOf<Preferences>()
        val until = TimeSource.Monotonic.markNow() + WAITED_AT_MOST
        while (writing.isAlive && until.hasNotPassedNow()) read += PreferencesFile(path).read()
        val actual = read - setOf(chosen, larger) to writing.isAlive

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `preferences written while the file is open for reading are kept once it is closed`() {
        // Given
        val path = folder.resolve("preferences.txt")
        val file = PreferencesFile(path)
        file.write(chosen)
        val expected = chosen.copy(textSize = TextSize.Huge)

        // When
        val writing = Files.newInputStream(path).use { thread { file.write(expected) }.also { it.join(OPEN_FOR) } }
        writing.join(WAITED_AT_MOST.inWholeMilliseconds)
        val actual = PreferencesFile(path).read()

        // Then
        assertEquals(expected, actual)
    }
}

/** Enough writes for a reader to meet one halfway many times over, were a write not whole the moment it lands. */
private const val WRITES = 2_000

/** How long a reader keeps the file open while a write is made, in milliseconds. */
private const val OPEN_FOR = 100L

/** The longest writes are waited for. */
private val WAITED_AT_MOST = 30.seconds
