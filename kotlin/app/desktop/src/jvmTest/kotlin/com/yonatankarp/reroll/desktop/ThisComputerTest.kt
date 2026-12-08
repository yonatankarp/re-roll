package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.kernel.version.Version
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

// The computer the game 1.1.0 is installed on, by what the JVM names its system and processor.
class ThisComputerTest {
    private val installed = Version.of("1.1.0")

    @Test
    fun `each system and processor installs the package built for it and no other`() {
        // Given
        val expected = mapOf(
            "Mac OS X on aarch64" to Platform.MAC_ARM64,
            "Mac OS X on x86_64" to Platform.MAC_X64,
            "Windows 11 on amd64" to Platform.WINDOWS_X64,
            "Windows 11 on aarch64" to null,
            "Linux with dpkg on amd64" to Platform.LINUX_X64_DEB,
            "Linux without dpkg on amd64" to Platform.LINUX_X64_RPM,
            "Linux with dpkg on aarch64" to null,
            "FreeBSD without dpkg on amd64" to null,
        )

        // When
        val actual = expected.keys.associateWith { machine ->
            val (system, processor) = machine.split(" on ")
            val debian = "with dpkg" in system
            ThisComputer(installed, system.substringBefore(" with"), processor, debian).platform
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each installer handed over is opened the system's own way`() {
        // Given
        val expected = mapOf(
            Platform.MAC_ARM64 to listOf("open", "Re-roll-1.1.0-update.dmg"),
            Platform.MAC_X64 to listOf("open", "Re-roll-1.1.0-update.dmg"),
            Platform.WINDOWS_X64 to listOf("msiexec", "/i", "Re-roll-1.1.0-update.msi"),
            Platform.LINUX_X64_DEB to listOf("xdg-open", "Re-roll-1.1.0-update.deb"),
            Platform.LINUX_X64_RPM to listOf("xdg-open", "Re-roll-1.1.0-update.rpm"),
        )

        // When
        val actual = Platform.entries.associateWith { platform ->
            var opened = emptyList<String>()
            ThisComputer(installed, start = { opened = it }).handOver(anInstallerFor(platform), INSTALLER)
            opened.dropLast(1) + Path.of(opened.last()).fileName.toString()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the installer opened holds the bytes downloaded`() {
        // Given
        var opened = emptyList<String>()
        val expected = INSTALLER.toList()

        // When
        ThisComputer(installed, start = { opened = it }).handOver(anInstallerFor(Platform.WINDOWS_X64), INSTALLER)
        val actual = Files.readAllBytes(Path.of(opened.last())).toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer the system cannot open is told with what it said`() {
        // Given
        val expected = "Cannot run program \"msiexec\""

        // When
        val actual = ThisComputer(installed, start = { throw java.io.IOException(expected) })
            .handOver(anInstallerFor(Platform.WINDOWS_X64), INSTALLER).exceptionOrNull()?.message

        // Then
        assertEquals(expected, actual)
    }
}

private val INSTALLER = "the Re-roll 1.2.0 installer".encodeToByteArray()

private fun anInstallerFor(platform: Platform) = Installer(platform, "https://example.org/Re-roll-1.2.0-$platform", "c2lnbmF0dXJl")
