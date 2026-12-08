package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.kernel.version.Version
import java.io.IOException
import java.lang.ProcessBuilder.Redirect
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFileAttributeView
import java.nio.file.attribute.PosixFilePermission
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
    fun `each installer handed over is named for the new release and opened the system's own way`() {
        // Given
        val expected = mapOf(
            Platform.MAC_ARM64 to listOf("open", "Re-roll-1.2.0-update.dmg"),
            Platform.MAC_X64 to listOf("open", "Re-roll-1.2.0-update.dmg"),
            Platform.WINDOWS_X64 to listOf("msiexec", "/i", "Re-roll-1.2.0-update.msi"),
            Platform.LINUX_X64_DEB to listOf("xdg-open", "Re-roll-1.2.0-update.deb"),
            Platform.LINUX_X64_RPM to listOf("xdg-open", "Re-roll-1.2.0-update.rpm"),
        )

        // When
        val actual = Platform.entries.associateWith { platform ->
            var opened = emptyList<String>()
            ThisComputer(installed, start = { opened = it }).handOver(anUpdateFor(platform), INSTALLER)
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
        ThisComputer(installed, start = { opened = it }).handOver(anUpdateFor(Platform.WINDOWS_X64), INSTALLER)
        val actual = Files.readAllBytes(Path.of(opened.last())).toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each installer handed over is written to a new folder only its owner can read`() {
        // Given
        val opened = mutableListOf<Path>()
        val computer = ThisComputer(installed, start = { opened.add(Path.of(it.last()).parent) })
        val expected = listOf(true, true, true)

        // When
        repeat(2) { computer.handOver(anUpdateFor(Platform.MAC_ARM64), INSTALLER) }
        val actual = listOf(opened.distinct().size == 2) + opened.map(::ownedAlone)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer the system cannot open is deleted with its folder`() {
        // Given
        var held: Path? = null
        val computer = ThisComputer(installed, folder = { Files.createTempDirectory("re-roll-update").also { held = it } }, start = { throw IOException("no msiexec") })
        val expected = false

        // When
        computer.handOver(anUpdateFor(Platform.WINDOWS_X64), INSTALLER)
        val actual = Files.exists(requireNotNull(held))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the system's installer runs with its output let go`() {
        // Given
        val expected = Redirect.DISCARD to Redirect.DISCARD

        // When
        val actual = opening(listOf("open", "Re-roll-1.2.0-update.dmg")).let { it.redirectOutput() to it.redirectError() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer the system cannot open is told with what it said`() {
        // Given
        val expected = "Cannot run program \"msiexec\""

        // When
        val actual = ThisComputer(installed, start = { throw IOException(expected) })
            .handOver(anUpdateFor(Platform.WINDOWS_X64), INSTALLER).exceptionOrNull()?.message

        // Then
        assertEquals(expected, actual)
    }
}

// Whether a folder may be read, written or entered by its owner alone; always, where the system has no such rights.
private fun ownedAlone(folder: Path): Boolean =
    Files.getFileAttributeView(folder, PosixFileAttributeView::class.java) == null ||
        Files.getPosixFilePermissions(folder) == setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE)

private val INSTALLER = "the Re-roll 1.2.0 installer".encodeToByteArray()

private fun anUpdateFor(platform: Platform) =
    Update(Version.of("1.2.0"), Installer(platform, "https://example.org/Re-roll-1.2.0-$platform", "0".repeat(64), INSTALLER.size.toLong()))
