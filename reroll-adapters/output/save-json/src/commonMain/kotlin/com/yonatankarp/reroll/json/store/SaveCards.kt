package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Instant

/**
 * A save's card written as a JSON object and read back: who kept it, when, the scene's title and painting, the hero
 * whether the story had ended and the steps played. What it does not show is left out; a field it does not know is passed over, so a
 * card written later with more on it is still read.
 */
internal object SaveCards {
    fun write(card: SaveCard): String = JsonObject(
        listOfNotNull(
            KIND to JsonPrimitive(kindOf(card.kind)),
            SAVED_AT to JsonPrimitive(card.savedAt.toString()),
            card.scene?.let { SCENE to JsonPrimitive(it) },
            card.picture?.let { PICTURE to JsonPrimitive(it.value) },
            card.hero?.let { HERO to JsonPrimitive(it) },
            ENDED to JsonPrimitive(card.ended),
            card.steps?.let { STEPS to JsonPrimitive(it) },
        ).toMap(),
    ).toString()

    /** The card [text] holds, or none when it is no card: not JSON, or a field missing or not what a card holds. */
    fun read(text: String): SaveCard? {
        val card = try {
            Json.parseToJsonElement(text)
        } catch (garbled: SerializationException) {
            return null
        }
        val fields = when (card) {
            is JsonObject -> card
            is JsonArray, is JsonPrimitive -> return null
        }
        val kind = fields.text(KIND)?.let { written -> SaveCard.Kind.entries.firstOrNull { kindOf(it) == written } } ?: return null
        val savedAt = fields.text(SAVED_AT)?.let(Instant::parseOrNull) ?: return null
        val ended = fields[ENDED].bare()?.toBooleanStrictOrNull() ?: return null
        val scene = fields.optional(SCENE) { it.takeIf(String::isNotBlank) } ?: return null
        val picture = fields.optional(PICTURE, PicturePath::parse) ?: return null
        val hero = fields.optional(HERO) { it.takeIf(String::isNotBlank) } ?: return null
        val steps = when (fields[STEPS]) {
            null, JsonNull -> null
            else -> fields[STEPS].bare()?.toIntOrNull()?.takeIf { it >= 1 } ?: return null
        }
        return SaveCard(kind, savedAt, scene.value, picture.value, hero.value, ended, steps)
    }

    private fun kindOf(kind: SaveCard.Kind): String = when (kind) {
        SaveCard.Kind.Autosave -> "autosave"
        SaveCard.Kind.Manual -> "manual"
    }

    /** The bare word this is, such as `true`, or none when it is a string, an array, an object or nothing. */
    private fun JsonElement?.bare(): String? = when (this) {
        is JsonPrimitive -> takeUnless { it.isString }?.content
        is JsonArray, is JsonObject, null -> null
    }

    /** The string written under [field], or none when another value or nothing is. */
    private fun JsonObject.text(field: String): String? = when (val value = get(field)) {
        is JsonPrimitive -> value.takeIf { it.isString }?.content
        is JsonArray, is JsonObject, null -> null
    }

    /**
     * What is written under [field], read by [read]: none in a [Field] when nothing is, and no [Field] when what is
     * written cannot be read.
     */
    private fun <T : Any> JsonObject.optional(field: String, read: (String) -> T?): Field<T>? = when (get(field)) {
        null, JsonNull -> Field(null)
        else -> text(field)?.let(read)?.let(::Field)
    }

    /** An optional field's [value], read. */
    private class Field<T : Any>(val value: T?)

    const val KIND = "kind"
    const val SAVED_AT = "savedAt"
    const val SCENE = "scene"
    const val PICTURE = "picture"
    const val HERO = "hero"
    const val ENDED = "ended"
    const val STEPS = "steps"
}
