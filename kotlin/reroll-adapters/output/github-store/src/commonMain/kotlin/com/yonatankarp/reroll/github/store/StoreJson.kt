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
 * What the store [repo] offers as its store.json lists it: `{"format": 1, "packages": [{"title": …, "size": <bytes>,
 * "parts": ["adventures/<id>", "rules/<id>", "worlds/<id>", "assets/<id>", "library/<file>", …]}, …]}`, each package's
 * kinds read from the folders of its parts, each once, in the order first met. Anything else, a part of another folder
 * among it, is not a list this game can read, told so, never thrown.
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
    val title = entry.text("title")?.takeIf(String::isNotBlank) ?: return null
    val size = entry.count("size") ?: return null
    val parts = entry["parts"] as? JsonArray ?: return null
    val kinds = parts.map { part -> (part as? JsonPrimitive)?.takeIf { it.isString }?.content?.let(::kindOf) ?: return null }
    return OfferedPackage(title, kinds.distinct(), size)
}

// A part is "<folder>/<name>", its folder one of the content folder's.
private fun kindOf(part: String): PackageKind? = when (part.substringBefore('/', missingDelimiterValue = "")) {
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
