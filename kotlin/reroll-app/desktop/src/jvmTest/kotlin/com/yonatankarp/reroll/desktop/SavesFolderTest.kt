package com.yonatankarp.reroll.desktop

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

// Where each system keeps the player's saves, for a player whose home is /home/ash.
class SavesFolderTest {
    private val home = Path.of("/home/ash")
    private val nothingSet: (String) -> String? = { null }

    @Test
    fun `a mac keeps the saves in application support`() {
        // Given
        val expected = Path.of("/home/ash/Library/Application Support/Re-roll/saves")

        // When
        val actual = savesFolder(home, "Mac OS X", nothingSet)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `windows keeps the saves in the roaming app data it names`() {
        // Given
        val expected = Path.of("/data/roaming/Re-roll/saves")

        // When
        val actual = savesFolder(home, "Windows 11") { if (it == "APPDATA") "/data/roaming" else null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `windows that names no app data keeps the saves in the roaming app data under home`() {
        // Given
        val expected = Path.of("/home/ash/AppData/Roaming/Re-roll/saves")

        // When
        val actual = savesFolder(home, "Windows 11", nothingSet)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `linux keeps the saves in the data folder it names`() {
        // Given
        val expected = Path.of("/data/ash/Re-roll/saves")

        // When
        val actual = savesFolder(home, "Linux") { if (it == "XDG_DATA_HOME") "/data/ash" else null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `linux that names no data folder or an empty one keeps the saves in the local share under home`() {
        // Given
        val expected = listOf(Path.of("/home/ash/.local/share/Re-roll/saves"), Path.of("/home/ash/.local/share/Re-roll/saves"))

        // When
        val actual = listOf(savesFolder(home, "Linux", nothingSet), savesFolder(home, "Linux") { "" })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `windows that names an empty or a relative app data keeps the saves in the roaming app data under home`() {
        // Given
        val expected = listOf(Path.of("/home/ash/AppData/Roaming/Re-roll/saves"), Path.of("/home/ash/AppData/Roaming/Re-roll/saves"))

        // When
        val actual = listOf(
            savesFolder(home, "Windows 11") { if (it == "APPDATA") "" else null },
            savesFolder(home, "Windows 11") { if (it == "APPDATA") "roaming" else null },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `linux that names a relative data folder keeps the saves in the local share under home`() {
        // Given
        val expected = Path.of("/home/ash/.local/share/Re-roll/saves")

        // When
        val actual = savesFolder(home, "Linux") { if (it == "XDG_DATA_HOME") "data/ash" else null }

        // Then
        assertEquals(expected, actual)
    }
}
