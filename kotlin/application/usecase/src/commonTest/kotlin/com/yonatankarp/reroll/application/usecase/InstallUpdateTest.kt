package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Computer
import com.yonatankarp.reroll.application.fixtures.ReleaseShelf
import com.yonatankarp.reroll.application.fixtures.SIGNED_INSTALLER
import com.yonatankarp.reroll.application.fixtures.aRelease
import com.yonatankarp.reroll.application.fixtures.anInstaller
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.application.port.output.Downloaded
import com.yonatankarp.reroll.kernel.version.Version
import kotlin.test.Test
import kotlin.test.assertEquals

// Installing the update to 1.2.0 the player chose, on a Mac with Apple silicon.
class InstallUpdateTest {
    private val installer = anInstaller(Platform.MAC_ARM64, "1.2.0")
    private val update = Update(Version.of("1.2.0"), installer)

    @Test
    fun `a signed installer is handed over to the system with the bytes downloaded`() {
        // Given
        val computer = Computer()
        val expected = listOf(installer to SIGNED_INSTALLER.decodeToString())

        // When
        InstallUpdateService(ReleaseShelf(aRelease("1.2.0")), computer)(update)
        val actual = computer.handedOver

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a signed installer handed over is told as handed over`() {
        // Given
        val expected = Installed.HandedOver

        // When
        val actual = InstallUpdateService(ReleaseShelf(aRelease("1.2.0")), Computer())(update)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tampered installer is refused and never handed over`() {
        // Given
        val computer = Computer()
        val releases = ReleaseShelf(aRelease("1.2.0"), downloaded = Downloaded.Tampered)
        val expected: Pair<Installed, List<Pair<Installer, String>>> = Installed.Tampered to emptyList()

        // When
        val actual = InstallUpdateService(releases, computer)(update) to computer.handedOver

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer that could not be downloaded is told with what was said and never handed over`() {
        // Given
        val computer = Computer()
        val releases = ReleaseShelf(aRelease("1.2.0"), downloaded = Downloaded.Failed("the connection was reset"))
        val expected: Pair<Installed, List<Pair<Installer, String>>> = Installed.Failed("the connection was reset") to emptyList()

        // When
        val actual = InstallUpdateService(releases, computer)(update) to computer.handedOver

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer the system cannot start is told with what it said`() {
        // Given
        val computer = Computer(started = Result.failure(IllegalStateException("msiexec was not found")))
        val expected = Installed.Failed("msiexec was not found")

        // When
        val actual = InstallUpdateService(ReleaseShelf(aRelease("1.2.0")), computer)(update)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the installer of the update chosen is the one downloaded`() {
        // Given
        val releases = ReleaseShelf(aRelease("1.2.0"))
        val expected = listOf(installer)

        // When
        InstallUpdateService(releases, Computer())(update)
        val actual = releases.downloads

        // Then
        assertEquals(expected, actual)
    }
}
