package com.yonatankarp.reroll.github.release

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.output.Downloaded
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.kernel.version.Version
import java.net.ServerSocket
import java.net.URI
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Release 1.2.0 on a releases page on this machine, its Windows installer signed with a key made for the test.
class GitHubReleasesTest {
    private val releaseKey = ThrowawayKey()
    private val installerBytes = "the Re-roll 1.2.0 MSI".encodeToByteArray()
    private val signature = releaseKey.sign(installerBytes)
    private val latestJson = """{"version": "1.2.0", "platforms": {"windows-x86_64": {"url":
        |"https://example.org/Re-roll-1.2.0-windows-x86_64.msi", "signature": "$signature"}}}""".trimMargin()
    private val page = ReleasePage(
        mapOf(
            "latest.json" to latestJson.encodeToByteArray(),
            "Re-roll-1.2.0-windows-x86_64.msi" to installerBytes,
            "Re-roll-1.2.0-tampered.msi" to "the Re-roll 1.2.0 MSI, changed".encodeToByteArray(),
        ),
    )
    private val releases = GitHubReleases(page.at("/latest/latest.json"), ReleaseKey.of(releaseKey.public))

    @AfterTest
    fun closeThePage() = page.close()

    @Test
    fun `the newest release is read through the latest link`() {
        // Given
        val expected = Latest.Found(
            Version.of("1.2.0"),
            mapOf(Platform.WINDOWS_X64 to Installer(Platform.WINDOWS_X64, "https://example.org/Re-roll-1.2.0-windows-x86_64.msi", signature)),
        )

        // When
        val actual = releases.latest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a releases page with no latest json is a failed reading saying what it answered`() {
        // Given
        val expected = Latest.Failed("latest.json couldn't be read: answered 404")

        // When
        val actual = GitHubReleases(page.at("/latest/nothing.json"), ReleaseKey.of(releaseKey.public)).latest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a releases page that cannot be reached is a failed reading`() {
        // Given
        val nowhere = ServerSocket(0).use { URI.create("http://127.0.0.1:${it.localPort}/latest/latest.json") }
        val expected = true

        // When
        val actual = GitHubReleases(nowhere, ReleaseKey.of(releaseKey.public)).latest().let { it is Latest.Failed && it.said.startsWith(COULD_NOT_READ) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer whose signature matches is given with its bytes`() {
        // Given
        val installer = Installer(Platform.WINDOWS_X64, page.at("/download/Re-roll-1.2.0-windows-x86_64.msi").toString(), signature)
        val expected = installerBytes.toList()

        // When
        val actual = releases.download(installer).signedBytes()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer that is not the one signed is told as tampered`() {
        // Given
        val installer = Installer(Platform.WINDOWS_X64, page.at("/download/Re-roll-1.2.0-tampered.msi").toString(), signature)
        val expected = Downloaded.Tampered

        // When
        val actual = releases.download(installer)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer that is not there is a failed download saying what it answered`() {
        // Given
        val url = page.at("/download/Re-roll-1.3.0-windows-x86_64.msi").toString()
        val expected = Downloaded.Failed("$url couldn't be downloaded: answered 404")

        // When
        val actual = releases.download(Installer(Platform.WINDOWS_X64, url, signature))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer url that is no address is a failed download and never an exception`() {
        // Given
        val expected = true

        // When
        val actual = releases.download(Installer(Platform.WINDOWS_X64, "https://exa mple.org/a.msi", signature)) is Downloaded.Failed

        // Then
        assertEquals(expected, actual)
    }
}

// The bytes of a download that was signed; any other is the test's failure.
private fun Downloaded.signedBytes(): List<Byte> = when (this) {
    is Downloaded.Signed -> bytes.toList()
    Downloaded.Tampered, is Downloaded.Failed -> error("Not signed: $this")
}

private const val COULD_NOT_READ = "latest.json couldn't be read: "
