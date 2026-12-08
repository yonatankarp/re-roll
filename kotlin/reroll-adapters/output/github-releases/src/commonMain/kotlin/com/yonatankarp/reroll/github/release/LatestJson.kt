package com.yonatankarp.reroll.github.release

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.kernel.version.Version
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The newest release as its latest.json lists it: `{"version": "1.2.0", "platforms": {"<platform>": {"url": …,
 * "sha256": "<hex>", "size": <bytes>}, …}}`, read only once its signature is checked. A platform the game does not
 * know is passed over, so a release may add one; anything else that is not so is [Latest.Failed], saying what is
 * wrong, never an exception. Where an installer may be downloaded from is the adapter's to say ([GitHubReleases]).
 */
fun latestOf(text: String): Latest {
    val json = try {
        Json.parseToJsonElement(text)
    } catch (_: IllegalArgumentException) {
        return Latest.Failed("latest.json is not JSON")
    }
    val release = json.asObject() ?: return Latest.Failed("latest.json is not an object")
    val written = release.text("version") ?: return Latest.Failed("latest.json has no version")
    val version = Version.parse(written) ?: return Latest.Failed("latest.json's version $written is not a version")
    val platforms = release["platforms"].asObject() ?: return Latest.Failed("latest.json has no platforms")
    val installers = Platform.entries.mapNotNull { platform ->
        val listed = platforms[platform.key] ?: return@mapNotNull null
        installerOf(platform, listed) ?: return Latest.Failed("latest.json's ${platform.key} has no url, SHA-256 or size")
    }
    return Latest.Found(version, installers.associateBy(Installer::platform))
}

/** The name latest.json lists a platform's installer under. */
internal val Platform.key: String
    get() = when (this) {
        Platform.MAC_ARM64 -> "darwin-aarch64"
        Platform.MAC_X64 -> "darwin-x86_64"
        Platform.WINDOWS_X64 -> "windows-x86_64"
        Platform.LINUX_X64_DEB -> "linux-x86_64-deb"
        Platform.LINUX_X64_RPM -> "linux-x86_64-rpm"
    }

private fun installerOf(platform: Platform, listed: JsonElement): Installer? {
    val entry = listed.asObject() ?: return null
    val url = entry.text("url")?.takeIf(String::isNotBlank) ?: return null
    val sha256 = entry.text("sha256")?.takeIf(SHA256::matches) ?: return null
    val size = entry.count("size")?.takeIf { it <= LARGEST_INSTALLER } ?: return null
    return Installer(platform, url, sha256, size)
}

private val SHA256 = Regex("[0-9a-f]{64}")

// An installer is a hundred megabytes or so; one listed past this is no installer the game would hold in memory.
private const val LARGEST_INSTALLER = 1L shl 30

private fun JsonElement?.asObject(): JsonObject? = when (this) {
    is JsonObject -> this
    is JsonArray, is JsonPrimitive, null -> null
}

// A whole number above nought, never one written as text.
private fun JsonObject.count(name: String): Long? = when (val value = this[name]) {
    is JsonPrimitive -> value.takeUnless { it.isString }?.content?.toLongOrNull()?.takeIf { it > 0 }
    is JsonArray, is JsonObject, null -> null
}

// A string, never a number, truth or null written where text belongs.
private fun JsonObject.text(name: String): String? = when (val value = this[name]) {
    is JsonPrimitive -> value.takeIf { it.isString }?.content
    is JsonArray, is JsonObject, null -> null
}
