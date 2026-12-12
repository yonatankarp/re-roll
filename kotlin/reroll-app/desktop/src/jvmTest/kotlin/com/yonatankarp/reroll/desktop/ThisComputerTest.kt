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
    private val temp = Files.createTempDirectory("this-computer")

    // What is left in the temporary folder, by name.
    private fun leftInTemp(): List<String> = Files.list(temp).use { entries -> entries.map { it.fileName.toString() }.sorted().toList() }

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
            ThisComputer(installed, temp = temp, start = { opened = it; null }).handOver(anUpdateFor(platform), INSTALLER)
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
        ThisComputer(installed, temp = temp, start = { opened = it; null }).handOver(anUpdateFor(Platform.WINDOWS_X64), INSTALLER)
        val actual = Files.readAllBytes(Path.of(opened.last())).toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each installer handed over is written to a new folder only its owner can read`() {
        // Given
        val opened = mutableListOf<Path>()
        val computer = ThisComputer(installed, temp = temp, start = { opened.add(Path.of(it.last()).parent); null })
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
        val computer = ThisComputer(installed, temp = temp, start = { throw IOException("no msiexec") })
        val expected = emptyList<String>()

        // When
        computer.handOver(anUpdateFor(Platform.WINDOWS_X64), INSTALLER)
        val actual = leftInTemp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer whose opener answers that it failed is told so and deleted with its folder`() {
        // Given
        val computer = ThisComputer(installed, temp = temp, start = { 1 })
        val expected = "xdg-open answered 1" to emptyList<String>()

        // When
        val told = computer.handOver(anUpdateFor(Platform.LINUX_X64_DEB), INSTALLER).exceptionOrNull()?.message
        val actual = told to leftInTemp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer whose opener answers that it opened it or is still running is handed over`() {
        // Given
        val answers = listOf(0, null)
        val expected = answers.map { true }

        // When
        val actual = answers.map { answer -> ThisComputer(installed, temp = temp, start = { answer }).handOver(anUpdateFor(Platform.MAC_ARM64), INSTALLER).isSuccess }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the installers earlier launches handed over are deleted at the next and nothing else`() {
        // Given
        val computer = ThisComputer(installed, temp = temp, start = { null })
        repeat(2) { computer.handOver(anUpdateFor(Platform.MAC_ARM64), INSTALLER) }
        Files.createDirectory(temp.resolve("another-programs-folder"))
        val expected = listOf("another-programs-folder")

        // When
        ThisComputer(installed, temp = temp).sweep()
        val actual = leftInTemp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a temporary folder that cannot be read leaves the sweep with nothing to delete rather than stopping the game`() {
        // Given
        val missing = temp.resolve("not-there")
        val expected = true

        // When
        val actual = runCatching { ThisComputer(installed, temp = missing).sweep() }.isSuccess

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opener that ends at once is heard answering whether it worked`() {
        // Given
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        val expected = listOf(0, 1)

        // When
        val actual = listOf(opened(listOf(java, "-version")), opened(listOf(java, "--no-such-option")))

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
        val actual = ThisComputer(installed, temp = temp, start = { throw IOException(expected) })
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
