package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.kernel.version.Version
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The computer the game 1.1.0 is installed on, by what the JVM names its system and processor.
class ThisComputerTest {
    private val installed = Version.of("1.1.0")
    private val update = Update(
        Version.of("1.2.0"),
        Installer(Platform.LINUX_X64, "https://github.com/o/r/releases/download/kotlin-v1.2.0/Re-roll-1.2.0-linux-x86_64.tar.gz", "0".repeat(64), 1),
    )

    @Test
    fun `each system is told its platform`() {
        // Given
        val expected = mapOf(
            ("Mac OS X" to "aarch64") to Platform.MAC_ARM64,
            ("Mac OS X" to "x86_64") to Platform.MAC_X64,
            ("Windows 11" to "amd64") to Platform.WINDOWS_X64,
            ("Windows 11" to "aarch64") to null,
            ("Linux" to "amd64") to Platform.LINUX_X64,
            ("Linux" to "aarch64") to null,
            ("FreeBSD" to "amd64") to null,
        )

        // When
        val actual = expected.keys.associateWith { (system, processor) -> ThisComputer(installed, system, processor).platform }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the release page is opened with the system's opener`() {
        // Given
        val opened = mutableListOf<List<String>>()
        val computers = listOf("Mac OS X", "Windows 11", "Linux").map { system ->
            ThisComputer(installed, system, "amd64") { command ->
                opened += command
                0
            }
        }
        val expected = listOf("open", "explorer", "xdg-open").map { listOf(it, "https://github.com/o/r/releases/tag/kotlin-v1.2.0") }

        // When
        computers.forEach { it.showRelease(update).getOrThrow() }
        val actual = opened

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opener that answers non-zero fails with what it answered`() {
        // Given
        val computer = ThisComputer(installed, "Linux", "amd64") { 3 }
        val expected = "xdg-open answered 3"

        // When
        val actual = computer.showRelease(update).exceptionOrNull()?.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `Windows' explorer answering 1 is no failure`() {
        // Given
        val computer = ThisComputer(installed, "Windows 11", "amd64") { 1 }
        val expected = null

        // When
        val actual = computer.showRelease(update).exceptionOrNull()?.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opener that cannot start fails with its message`() {
        // Given
        val computer = ThisComputer(installed, "Linux", "amd64") { throw IOException("xdg-open was not found") }
        val expected = "xdg-open was not found"

        // When
        val actual = computer.showRelease(update).exceptionOrNull()?.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `releasePageOf rejects a url that is not a release download`() {
        // Given
        val url = "https://github.com/o/r/archive/main.zip"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { releasePageOf(url) }.message

        // Then
        assertEquals("$url isn't a release's download", actual)
    }
}
