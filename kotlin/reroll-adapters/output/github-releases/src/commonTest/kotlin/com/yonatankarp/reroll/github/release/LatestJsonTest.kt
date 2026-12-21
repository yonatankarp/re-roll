package com.yonatankarp.reroll.github.release

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.kernel.version.Version
import kotlin.test.Test
import kotlin.test.assertEquals

// Reading the latest.json the release workflow writes for release 1.2.0.
class LatestJsonTest {
    @Test
    fun `a release lists the installer of each platform it was built for`() {
        // Given
        val text = aLatestJson(Platform.entries)
        val expected = Latest.Found(Version.of("1.2.0"), Platform.entries.associateWith(::theInstallerFor))

        // When
        val actual = latestOf(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the latest json the release workflow writes is read with each platform under its own name`() {
        // Given
        val text = """
            {
              "version": "1.2.0",
              "platforms": {
                "darwin-aarch64": {
                  "url": "$URL-darwin-aarch64.dmg",
                  "sha256": "$SHA_A",
                  "size": 70582012
                },
                "darwin-x86_64": {
                  "url": "$URL-darwin-x86_64.dmg",
                  "sha256": "$SHA_B",
                  "size": 72970443
                },
                "linux-x86_64-deb": {
                  "url": "$URL-linux-x86_64.deb",
                  "sha256": "$SHA_C",
                  "size": 63757318
                },
                "linux-x86_64-rpm": {
                  "url": "$URL-linux-x86_64.rpm",
                  "sha256": "$SHA_D",
                  "size": 73400320
                },
                "windows-x86_64": {
                  "url": "$URL-windows-x86_64.msi",
                  "sha256": "$SHA_E",
                  "size": 70361088
                }
              }
            }
        """.trimIndent()
        val expected = Latest.Found(
            Version.of("1.2.0"),
            listOf(
                Installer(Platform.MAC_ARM64, "$URL-darwin-aarch64.dmg", SHA_A, 70582012),
                Installer(Platform.MAC_X64, "$URL-darwin-x86_64.dmg", SHA_B, 72970443),
                Installer(Platform.LINUX_X64_DEB, "$URL-linux-x86_64.deb", SHA_C, 63757318),
                Installer(Platform.LINUX_X64_RPM, "$URL-linux-x86_64.rpm", SHA_D, 73400320),
                Installer(Platform.WINDOWS_X64, "$URL-windows-x86_64.msi", SHA_E, 70361088),
            ).associateBy(Installer::platform),
        )

        // When
        val actual = latestOf(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer listed at the largest size the game holds is read`() {
        // Given
        val text = """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "$URL-darwin-aarch64.dmg", "sha256": "$SHA_A",
            |"size": 1073741824}}}""".trimMargin()
        val expected = Latest.Found(
            Version.of("1.2.0"),
            mapOf(Platform.MAC_ARM64 to Installer(Platform.MAC_ARM64, "$URL-darwin-aarch64.dmg", SHA_A, 1_073_741_824)),
        )

        // When
        val actual = latestOf(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a release built for some platforms lists only theirs`() {
        // Given
        val built = listOf(Platform.MAC_X64, Platform.LINUX_X64_RPM)
        val expected = Latest.Found(Version.of("1.2.0"), built.associateWith(::theInstallerFor))

        // When
        val actual = latestOf(aLatestJson(built))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a platform the game does not know is passed over`() {
        // Given
        val text = """{"version": "1.2.0", "platforms": {"linux-aarch64-deb": {"url": "https://example.org/arm.deb",
            |"sha256": "$SHA_A", "size": 1}, ${entryFor(Platform.WINDOWS_X64)}}}""".trimMargin()
        val expected = Latest.Found(Version.of("1.2.0"), mapOf(Platform.WINDOWS_X64 to theInstallerFor(Platform.WINDOWS_X64)))

        // When
        val actual = latestOf(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what is not a release is told as a failure saying what is wrong`() {
        // Given
        val expected = mapOf(
            "a release" to "latest.json is not JSON",
            "[]" to "latest.json is not an object",
            """{"platforms": {}}""" to "latest.json has no version",
            """{"version": 1.2, "platforms": {}}""" to "latest.json has no version",
            """{"version": "1.2", "platforms": {}}""" to "latest.json's version 1.2 is not a version",
            """{"version": "1.2.0"}""" to "latest.json has no platforms",
            """{"version": "1.2.0", "platforms": []}""" to "latest.json has no platforms",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": "https://example.org/a.dmg"}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"sha256": "$SHA_A", "size": 1}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": " ", "sha256": "$SHA_A", "size": 1}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg", "size": 1}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg", "sha256": "${SHA_A.uppercase()}", "size": 1}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg", "sha256": "${SHA_A.drop(1)}", "size": 1}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg", "sha256": "$SHA_A"}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg", "sha256": "$SHA_A", "size": "1"}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg", "sha256": "$SHA_A", "size": 0}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg", "sha256": "$SHA_A", "size": 1.5}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg", "sha256": "$SHA_A", "size": 1073741825}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg", "sha256": "$SHA_A", "size": 9223372036854775807}}}""" to
                "latest.json's darwin-aarch64 has no url, SHA-256 or size",
        )

        // When
        val actual = expected.keys.associateWith { text -> latestOf(text).toldAs() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one bad installer fails the release whether it is listed first in the middle or last`() {
        // Given
        val listed = listOf(Platform.MAC_ARM64, Platform.WINDOWS_X64, Platform.LINUX_X64_DEB)
        val expected = listed.associateWith { "latest.json's ${it.key} has no url, SHA-256 or size" }

        // When
        val actual = listed.associateWith { bad ->
            val entries = listed.joinToString(", ") { if (it == bad) """"${it.key}": {"url": "${it.key}"}""" else entryFor(it) }
            latestOf("""{"version": "1.2.0", "platforms": {$entries}}""").toldAs()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a latest json cut short anywhere is a failure and never an exception`() {
        // Given
        val text = aLatestJson(Platform.entries)
        val expected = text.indices.map { true }

        // When
        val actual = text.indices.map { end -> latestOf(text.take(end)) is Latest.Failed }

        // Then
        assertEquals(expected, actual)
    }
}

/** The latest.json of release 1.2.0 with an installer for each of [platforms]. */
private fun aLatestJson(platforms: List<Platform>): String =
    """{"version": "1.2.0", "platforms": {${platforms.joinToString(", ", transform = ::entryFor)}}}"""

private fun entryFor(platform: Platform): String {
    val installer = theInstallerFor(platform)
    return """"${platform.key}": {"url": "${installer.url}", "sha256": "${installer.sha256}", "size": ${installer.size}}"""
}

private fun theInstallerFor(platform: Platform): Installer =
    Installer(platform, "$URL-${platform.key}", SHA_A.dropLast(1) + platform.ordinal, 1_000L + platform.ordinal)

private const val URL = "https://github.com/example/re-roll/releases/download/kotlin-v1.2.0/Re-roll-1.2.0"
private const val SHA_A = "0d5f2c4b7e1a9c3f6b8d0e2a4c6f8b1d3e5a7c9f0b2d4e6a8c1f3b5d7e9a0c2f"
private const val SHA_B = "1e6a3d5c8f2b0d4a7c9e1f3b5d8a0c2e4f6b9d1a3c5e7f0b2d4a6c8e1f3b5d7a"
private const val SHA_C = "2f7b4e6d9a3c1e5b8d0f2a4c6e9b1d3f5a7c0e2b4d6f8a1c3e5b7d9f0a2c4e6b"
private const val SHA_D = "3a8c5f7e0b4d2f6c9e1a3b5d7f0c2e4a6b8d1f3c5e7a9b0d2f4c6e8a1b3d5f7c"
private const val SHA_E = "4b9d6a8f1c5e3a7d0f2b4c6e8a1d3f5b7c9e0a2d4f6b8c1e3a5d7f9b0c2e4a6d"

// What a reading is told as: a failure's words, or the release found.
private fun Latest.toldAs(): String = when (this) {
    is Latest.Failed -> said
    is Latest.Found -> toString()
}
