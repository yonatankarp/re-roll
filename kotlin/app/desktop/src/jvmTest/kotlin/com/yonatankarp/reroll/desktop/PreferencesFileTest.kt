package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.preferences.Preferences
import java.nio.file.Files
import kotlin.io.path.createDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeBytes
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
