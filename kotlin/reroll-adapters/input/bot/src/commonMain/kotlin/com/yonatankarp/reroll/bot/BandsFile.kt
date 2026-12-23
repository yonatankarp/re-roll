package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** The keys a band of a bands file has, all of them and no other. */
private val KEYS = setOf("adventure", "difficulty", "low", "high")

/**
 * The defeat bands a bands file [written] lists, in its order: a JSON list of at least one object of exactly an
 * `adventure` id, a `difficulty` option and the `low` and `high` percent, whole numbers, of a [DefeatBand]. Anything
 * else is refused with an [IllegalArgumentException] that says what is wrong, and which band, counted from 1.
 */
internal fun bandsOf(written: String): List<DefeatBand> {
    val listed = try {
        Json.parseToJsonElement(written)
    } catch (refused: SerializationException) {
        throw IllegalArgumentException("A bands file is JSON: ${refused.message.orEmpty().lineSequence().first()}")
    }
    require(listed is JsonArray && listed.isNotEmpty()) { "A bands file is a list of at least one band" }
    return listed.mapIndexed { at, band ->
        try {
            bandOf(band)
        } catch (refused: IllegalArgumentException) {
            throw IllegalArgumentException("Band ${at + 1}: ${refused.message}")
        }
    }
}

private fun bandOf(band: JsonElement): DefeatBand {
    // shortcut: kotlinx.serialization's JSON reader keeps the last of a key written twice and tells no one, so such a band
    // reads as its last value; upgrade to a reader that sees duplicate keys if a bands file is ever written by hand at scale.
    require(band is JsonObject && band.keys == KEYS) { "a band has exactly the keys ${KEYS.joinToString(", ")}" }
    val adventure = band.text("adventure")
    return DefeatBand(
        requireNotNull(PluginId.parse(adventure)) { "$adventure is not an adventure's id" },
        Option.Id(band.text("difficulty")),
        band.whole("low"),
        band.whole("high"),
    )
}

private fun JsonObject.text(key: String): String {
    val value = getValue(key)
    require(value is JsonPrimitive && value.isString && value.content.isNotBlank()) { "$key is a text that is not blank" }
    return value.content
}

private fun JsonObject.whole(key: String): Int {
    val value = getValue(key)
    return requireNotNull((value as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull) { "$key is a whole number" }
}
