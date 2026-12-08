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
            |"signature": "c2ln"}, ${entryFor(Platform.WINDOWS_X64)}}}""".trimMargin()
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
                "latest.json's darwin-aarch64 has no HTTPS url or signature",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"signature": "c2ln"}}}""" to
                "latest.json's darwin-aarch64 has no HTTPS url or signature",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "http://example.org/a.dmg", "signature": "c2ln"}}}""" to
                "latest.json's darwin-aarch64 has no HTTPS url or signature",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg"}}}""" to
                "latest.json's darwin-aarch64 has no HTTPS url or signature",
            """{"version": "1.2.0", "platforms": {"darwin-aarch64": {"url": "https://example.org/a.dmg", "signature": " "}}}""" to
                "latest.json's darwin-aarch64 has no HTTPS url or signature",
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
        val expected = listed.associateWith { "latest.json's ${it.key} has no HTTPS url or signature" }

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
    return """"${platform.key}": {"url": "${installer.url}", "signature": "${installer.signature}"}"""
}

private fun theInstallerFor(platform: Platform): Installer =
    Installer(platform, "https://github.com/example/re-roll/releases/download/kotlin-v1.2.0/Re-roll-1.2.0-${platform.key}", "c2lnbmVkIGJ5ICR7cGxhdGZvcm19")

// What a reading is told as: a failure's words, or the release found.
private fun Latest.toldAs(): String = when (this) {
    is Latest.Failed -> said
    is Latest.Found -> toString()
}
