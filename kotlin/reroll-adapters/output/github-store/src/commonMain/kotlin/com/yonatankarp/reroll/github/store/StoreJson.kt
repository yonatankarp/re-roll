package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * What the store [repo] offers as its store.json lists it: `{"format": 1, "packages": [{"id": <id>, "title": …,
 * "file": "<name>.zip", "size": <bytes>, "sha256": <64 hex digits>, "parts": ["adventures/<id>", "rules/<id>",
 * "worlds/<id>", "assets/<id>", "library/<file>", …], "plugins": [{"id": <id>, "kind": "adventure" | "rules" | "world",
 * "version": …, "distribution": "shipped" | "private", "requires": [<id>, …]}, …]}, …]}`, each package's kinds read
 * from the folders of its parts, each once, in the order first met. Anything else, a field missing or a part of another
 * folder or naming more than one name (`adventures/../x`) among it, is not a list this game can read, told so, never
 * thrown.
 */
fun offerOf(repo: StoreRepo, text: String): StoreOffer {
    val unread = StoreOffer.Unread("$repo's $STORE_INDEX isn't one this game can read.", tokenRefused = false)
    val json = try {
        Json.parseToJsonElement(text)
    } catch (_: IllegalArgumentException) {
        return unread
    }
    val index = json.asObject() ?: return unread
    if (index.count("format") != FORMAT) return unread
    val listed = index["packages"] as? JsonArray ?: return unread
    return StoreOffer.Read(listed.map { packageOf(it) ?: return unread })
}

private fun packageOf(listed: JsonElement): OfferedPackage? {
    val entry = listed.asObject() ?: return null
    if (entry.text("id")?.let(ID::matches) != true) return null
    val title = entry.text("title")?.takeIf(String::isNotBlank) ?: return null
    if (entry.text("file")?.let(FILE::matches) != true) return null
    val size = entry.count("size") ?: return null
    if (entry.text("sha256")?.let(SHA256::matches) != true) return null
    val parts = entry["parts"] as? JsonArray ?: return null
    val kinds = parts.map { part -> (part as? JsonPrimitive)?.takeIf { it.isString }?.content?.let(::kindOf) ?: return null }
    val plugins = entry["plugins"] as? JsonArray ?: return null
    if (!plugins.all(::isPlugin)) return null
    return OfferedPackage(title, kinds.distinct(), size)
}

// A plugin a package installs: its id, kind, version, distribution and the ids it requires.
private fun isPlugin(listed: JsonElement): Boolean {
    val entry = listed.asObject() ?: return false
    val requires = entry["requires"] as? JsonArray ?: return false
    return entry.text("id")?.let(ID::matches) == true &&
        entry.text("kind") in PLUGIN_KINDS &&
        entry.text("version") != null &&
        entry.text("distribution") in DISTRIBUTIONS &&
        requires.all { needed -> (needed as? JsonPrimitive)?.takeIf { it.isString }?.content?.let(ID::matches) == true }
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

// A package's or plugin's id, a package's zip, a zip's SHA-256, and a part: a content folder and one name in it.
private val ID = Regex("[a-z0-9][a-z0-9.-]*")
private val FILE = Regex("[a-z0-9][a-z0-9.-]*\\.zip")
private val SHA256 = Regex("[0-9a-f]{64}")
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
