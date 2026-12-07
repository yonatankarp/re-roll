package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * The fields of one object of a save, read where it stands in the save: [at], the keys and indices that lead to it
 * from the save's top. A field missing, of another shape, or that does not read as what is asked for leaves the save
 * unreadable as malformed at that field; nothing read from it is ever half built.
 */
class Fields internal constructor(private val json: JsonObject, private val at: String) {
    /** The text under [key]. */
    internal fun text(key: String): String = text(json[key], key)

    /** The whole number under [key]. */
    fun whole(key: String): Int = whole(json[key], key)

    /** The whole number under [key], of any size, as the save writes it. */
    internal fun wholeAsWritten(key: String): String =
        primitive(json[key], key).takeUnless { it.isString }?.content
            ?.takeIf { it.toDoubleOrNull()?.isWhole() == true }
            ?: throw malformed(key)

    /** The truth value under [key]. */
    internal fun truth(key: String): Boolean = truth(json[key], key)

    /** What the text under [key] reads as, by [read], which gives none, or refuses, for a text that names nothing. */
    fun <T> value(key: String, read: (String) -> T?): T = parsed(text(key), key, read)

    /** What the text under [key] reads as by [read], or none when there is nothing under it. */
    internal fun <T> valueOrNull(key: String, read: (String) -> T?): T? =
        json[key]?.takeUnless { it is JsonNull }?.let { parsed(text(it, key), key, read) }

    /** What the object under [key] reads as, by [read]. */
    internal fun <T> fields(key: String, read: (Fields) -> T): T = built(element(json[key], key), "$at.$key", read)

    /** What each text in the list under [key] reads as by [read], in the list's order. */
    fun <T> values(key: String, read: (String) -> T?): List<T> =
        list(key).mapIndexed { index, item -> parsed(text(item, "$key.$index"), "$key.$index", read) }

    /** What each object in the list under [key] reads as by [read], in the list's order. */
    internal fun <T> objects(key: String, read: (Fields) -> T): List<T> =
        list(key).mapIndexed { index, item -> built(element(item, "$key.$index"), "$at.$key.$index", read) }

    /** The whole number each name in the object under [key] holds, each name read as a key by [read]. */
    internal fun <K> wholes(key: String, read: (String) -> K?): Map<K, Int> =
        named(key, read) { value, place -> whole(value, place) }

    /** The whole number, up to 2^53 - 1 from 0, each name in the object under [key] holds, read as a key by [read]. */
    fun <K> longWholes(key: String, read: (String) -> K?): Map<K, Long> =
        named(key, read) { value, place -> longWhole(value, place) }

    /** The truth value each name in the object under [key] holds, each name read as a key by [read]. */
    internal fun <K> truths(key: String, read: (String) -> K?): Map<K, Boolean> =
        named(key, read) { value, place -> truth(value, place) }

    /** What the text each name in the object under [key] holds reads as by [read], each name read as a key by [name]. */
    internal fun <K, T> texts(key: String, name: (String) -> K?, read: (String) -> T?): Map<K, T> =
        named(key, name) { value, place -> parsed(text(value, place), place, read) }

    /** What this object reads as by [read] for the kind it names, which gives none for a kind it does not know. */
    internal fun <T> ofKind(read: (String) -> T?): T {
        val kind = text(KIND)
        return read(kind) ?: throw Flawed(SaveFlaw.UnknownKind(at, kind))
    }

    private fun <K, T> named(key: String, read: (String) -> K?, item: (JsonElement, String) -> T): Map<K, T> =
        element(json[key], key).entries.associate { (name, value) ->
            parsed(name, "$key.$name", read) to item(value, "$key.$name")
        }

    private fun list(key: String): JsonArray = when (val element = json[key]) {
        is JsonArray -> element
        is JsonObject, is JsonPrimitive, null -> throw malformed(key)
    }

    private fun element(element: JsonElement?, place: String): JsonObject = when (element) {
        is JsonObject -> element
        is JsonArray, is JsonPrimitive, null -> throw malformed(place)
    }

    private fun primitive(element: JsonElement?, place: String): JsonPrimitive = when (element) {
        is JsonPrimitive -> element
        is JsonArray, is JsonObject, null -> throw malformed(place)
    }

    private fun text(element: JsonElement?, place: String): String =
        primitive(element, place).takeIf { it.isString }?.content ?: throw malformed(place)

    private fun whole(element: JsonElement?, place: String): Int =
        longWhole(element, place).takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt() ?: throw malformed(place)

    // Written as digits, or with a fraction or an exponent that comes out whole, and no further from 0 than a double
    // holds every whole number, so reading it as one loses nothing.
    private fun longWhole(element: JsonElement?, place: String): Long =
        primitive(element, place).takeUnless { it.isString }?.content?.toDoubleOrNull()
            ?.takeIf { it.isWhole() }?.toLong()
            ?.takeIf { it in -EXACT..EXACT }
            ?: throw malformed(place)

    private fun truth(element: JsonElement?, place: String): Boolean =
        primitive(element, place).takeUnless { it.isString }?.booleanOrNull ?: throw malformed(place)

    private fun <T> parsed(text: String, place: String, read: (String) -> T?): T =
        refusedAs(place) { read(text) } ?: throw malformed(place)

    private fun malformed(place: String) = Flawed(SaveFlaw.Malformed("$at.$place"))

    // A domain value refuses to be built from what it cannot hold; read from a save, that is a malformed field.
    private fun <T> refusedAs(place: String, build: () -> T): T = try {
        build()
    } catch (refused: IllegalArgumentException) {
        throw malformed(place)
    }

    companion object {
        /** What the object [json] at the save's top reads as by [read]. */
        internal fun <T> top(json: JsonElement, read: (Fields) -> T): T = built(
            when (json) {
                is JsonObject -> json
                is JsonArray, is JsonPrimitive -> throw Flawed(SaveFlaw.Malformed(TOP))
            },
            TOP,
            read,
        )

        private fun <T> built(json: JsonObject, at: String, read: (Fields) -> T): T = try {
            read(Fields(json, at))
        } catch (refused: IllegalArgumentException) {
            throw Flawed(SaveFlaw.Malformed(at))
        }

        private const val TOP = "save"

        /** The furthest from 0 a whole number is read: 2^53 - 1, the last a double holds exactly. */
        private const val EXACT = 9_007_199_254_740_991L

        // Neither an infinity nor NaN leaves 0 over.
        private fun Double.isWhole(): Boolean = this % 1.0 == 0.0
    }
}
