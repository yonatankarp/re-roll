package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Computer
import com.yonatankarp.reroll.application.fixtures.ReleaseShelf
import com.yonatankarp.reroll.application.fixtures.aRelease
import com.yonatankarp.reroll.application.fixtures.anInstaller
import com.yonatankarp.reroll.application.port.input.update.Checked
import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.kernel.version.Version
import kotlin.test.Test
import kotlin.test.assertEquals

// Looking for an update: the game 1.1.0 installed, on a Mac with Apple silicon unless a case says otherwise.
class CheckForUpdateTest {
    private fun Checked.offered(): Update = when (this) {
        is Checked.Ready -> update
        Checked.UpToDate, is Checked.Failed -> error("No update was offered: $this")
    }

    @Test
    fun `a newer release is offered with its installer for this machine`() {
        // Given
        val releases = ReleaseShelf(aRelease("1.2.0"))
        val expected = Checked.Ready(Update(Version.of("1.2.0"), anInstaller(Platform.MAC_ARM64, "1.2.0")))

        // When
        val actual = CheckForUpdateService(releases, Computer())()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the release of the version installed is not offered again`() {
        // Given
        val releases = ReleaseShelf(aRelease("1.1.0"))
        val expected = Checked.UpToDate

        // When
        val actual = CheckForUpdateService(releases, Computer())()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older release is never offered as an update`() {
        // Given
        val releases = ReleaseShelf(aRelease("1.0.9"))
        val expected = Checked.UpToDate

        // When
        val actual = CheckForUpdateService(releases, Computer(installed = "1.1.0"))()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each platform is offered its own installer`() {
        // Given
        val releases = ReleaseShelf(aRelease("1.2.0"))
        val expected = Platform.entries.associateWith { anInstaller(it, "1.2.0") }

        // When
        val actual = Platform.entries.associateWith { platform ->
            CheckForUpdateService(releases, Computer(platform = platform))().offered().installer
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a release with no installer for this machine offers nothing`() {
        // Given
        val releases = ReleaseShelf(aRelease("1.2.0", Platform.MAC_X64, Platform.WINDOWS_X64, Platform.LINUX_X64_DEB))
        val expected = Checked.UpToDate

        // When
        val actual = CheckForUpdateService(releases, Computer(platform = Platform.MAC_ARM64))()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a machine no release is built for is offered nothing`() {
        // Given
        val releases = ReleaseShelf(aRelease("1.2.0"))
        val expected = Checked.UpToDate

        // When
        val actual = CheckForUpdateService(releases, Computer(platform = null))()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `releases that cannot be read are told as a failed check with what was said`() {
        // Given
        val releases = ReleaseShelf(Latest.Failed("GitHub could not be reached"))
        val expected = Checked.Failed("GitHub could not be reached")

        // When
        val actual = CheckForUpdateService(releases, Computer())()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `looking for an update downloads nothing`() {
        // Given
        val releases = ReleaseShelf(aRelease("1.2.0"))
        val expected = emptyList<Installer>()

        // When
        CheckForUpdateService(releases, Computer())()
        val actual = releases.downloads

        // Then
        assertEquals(expected, actual)
    }
}
