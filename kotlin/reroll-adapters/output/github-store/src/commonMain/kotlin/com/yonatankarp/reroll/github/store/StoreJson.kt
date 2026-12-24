package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.IndexedPackage
import com.yonatankarp.reroll.application.port.output.IndexedPlugin
import com.yonatankarp.reroll.application.port.output.StoreIndex
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The packages the store [repo] lists in its store.json: `{"format": 1, "packages": [{"id": …, "title": …, "file":
 * "<id>.zip", "size": <bytes>, "sha256": <64 hex digits>, "parts": ["adventures/<id>", "rules/<id>", "worlds/<id>",
 * "assets/<id>", "library/<file>", …], "plugins": [{"id": …, "kind": "adventure" | "rules" | "world", "version": …,
 * "distribution": "shipped" | "private", "requires": [<plugin id>, …]}, …]}, …]}`, as the old game's StoreIndexSchema
 * (tag `ts-final`) has it, each package's kinds read from the folders of its parts, each once, in the order first met.
 * Anything else, a field missing, a part of another folder or naming more than one name (`adventures/../x`), a zip
 * named other than for its package or a package listed twice among it, is not a list this game can read, told so,
 * never thrown.
 */
fun indexOf(repo: StoreRepo, text: String): StoreIndex {
    val unread = StoreIndex.Unread("$repo's $STORE_INDEX isn't one this game can read.", tokenRefused = false)
    val json = try {
        Json.parseToJsonElement(text)
    } catch (_: IllegalArgumentException) {
        return unread
    }
    val index = json.asObject() ?: return unread
    if (index.count("format") != FORMAT) return unread
    val listed = index["packages"] as? JsonArray ?: return unread
    val packages = listed.map { packageOf(it) ?: return unread }
    if (packages.distinctBy { it.id }.size != packages.size) return unread
    return StoreIndex.Read(packages)
}

private fun packageOf(listed: JsonElement): IndexedPackage? {
    val entry = listed.asObject() ?: return null
    val id = entry.text("id")?.let(PackageId::parse) ?: return null
    val title = entry.text("title")?.takeIf(String::isNotBlank) ?: return null
    val file = entry.text("file")?.takeIf { it == "${id.value}.zip" } ?: return null
    val size = entry.count("size") ?: return null
    val sha256 = entry.text("sha256")?.takeIf(SHA256::matches) ?: return null
    val parts = entry["parts"] as? JsonArray ?: return null
    val kinds = parts.map { part -> (part as? JsonPrimitive)?.takeIf { it.isString }?.content?.let(::kindOf) ?: return null }
    val plugins = entry["plugins"] as? JsonArray ?: return null
    return IndexedPackage(id, title, kinds.distinct(), file, size, sha256, plugins.map { pluginOf(it) ?: return null })
}

private fun pluginOf(listed: JsonElement): IndexedPlugin? {
    val entry = listed.asObject() ?: return null
    val id = entry.text("id")?.let(PluginId::parse) ?: return null
    if (entry.text("kind") !in PLUGIN_KINDS || entry.text("version") == null || entry.text("distribution") !in DISTRIBUTIONS) return null
    val requires = entry["requires"] as? JsonArray ?: return null
    return IndexedPlugin(id, requires.map { needed -> (needed as? JsonPrimitive)?.takeIf { it.isString }?.content?.let(PluginId::parse) ?: return null })
}

// A part is "<folder>/<name>", its folder one of the content folder's and its name a single plain one.
private fun kindOf(part: String): PackageKind? = if (!PART.matches(part)) null else when (part.substringBefore('/')) {
    "adventures" -> PackageKind.Adventure
    "rules" -> PackageKind.Rules
    "worlds" -> PackageKind.World
    "assets" -> PackageKind.Art
    "library" -> PackageKind.Library
    else -> null
}

/** The file a store's release lists its packages in. */
const val STORE_INDEX = "store.json"

private const val FORMAT = 1L

// A zip's SHA-256 as the packer writes it: 64 hex digits, lower case.
private val SHA256 = Regex("[0-9a-f]{64}")

// A part: a content folder and one plain name in it.
private val PART = Regex("(adventures|rules|worlds|assets|library)/[a-z0-9][a-z0-9.-]*")

// The kinds of plugin a store's package installs, and how each may be given out.
private val PLUGIN_KINDS = setOf("adventure", "rules", "world")
private val DISTRIBUTIONS = setOf("shipped", "private")

private fun JsonElement?.asObject(): JsonObject? = when (this) {
    is JsonObject -> this
    is JsonArray, is JsonPrimitive, null -> null
}

// A whole number, nought or above, never one written as text.
private fun JsonObject.count(name: String): Long? = when (val value = this[name]) {
    is JsonPrimitive -> value.takeUnless { it.isString }?.content?.toLongOrNull()?.takeIf { it >= 0 }
    is JsonArray, is JsonObject, null -> null
}

// A string, never a number, truth or null written where text belongs.
private fun JsonObject.text(name: String): String? = when (val value = this[name]) {
    is JsonPrimitive -> value.takeIf { it.isString }?.content
    is JsonArray, is JsonObject, null -> null
}
