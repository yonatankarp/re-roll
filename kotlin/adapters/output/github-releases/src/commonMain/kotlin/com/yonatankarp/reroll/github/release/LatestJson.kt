package com.yonatankarp.reroll.github.release

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.kernel.version.Version
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The newest release as its latest.json lists it: `{"version": "1.2.0", "platforms": {"<platform>": {"url": …,
 * "signature": …}, …}}`, each installer downloaded over HTTPS. A platform the game does not know is passed over, so a
 * release may add one; anything else that is not so is [Latest.Failed], saying what is wrong, never an exception.
 */
fun latestOf(text: String): Latest {
    val json = try {
        Json.parseToJsonElement(text)
    } catch (_: IllegalArgumentException) {
        return Latest.Failed("latest.json is not JSON")
    }
    val release = json as? JsonObject ?: return Latest.Failed("latest.json is not an object")
    val written = release.text("version") ?: return Latest.Failed("latest.json has no version")
    val version = Version.parse(written) ?: return Latest.Failed("latest.json's version $written is not a version")
    val platforms = release["platforms"] as? JsonObject ?: return Latest.Failed("latest.json has no platforms")
    val installers = Platform.entries.mapNotNull { platform ->
        val listed = platforms[platform.key] ?: return@mapNotNull null
        installerOf(platform, listed) ?: return Latest.Failed("latest.json's ${platform.key} has no HTTPS url or signature")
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
    val entry = listed as? JsonObject ?: return null
    val url = entry.text("url")?.takeIf { it.startsWith("https://") } ?: return null
    val signature = entry.text("signature")?.takeIf(String::isNotBlank) ?: return null
    return Installer(platform, url, signature)
}

private fun JsonObject.text(name: String): String? = (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.content
