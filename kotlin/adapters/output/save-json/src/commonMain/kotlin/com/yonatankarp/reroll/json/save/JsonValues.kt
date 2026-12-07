package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.save.record.Stored
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * Stored values as JSON and back: text as a string, a whole number as a number, truth as `true` or `false`, a list as
 * an array, a record as an object in its order, and nothing as `null`. Reading never refuses: a number that is not
 * whole, or further from 0 than 2^53 - 1, where a double stops holding every whole number, is read as what no reader
 * takes, so the save is refused there only if something reads it.
 */
internal object JsonValues {
    fun write(stored: Stored): JsonElement = when (stored) {
        is Stored.Text -> JsonPrimitive(stored.text)
        is Stored.Whole -> JsonPrimitive(stored.whole)
        is Stored.Truth -> JsonPrimitive(stored.truth)
        is Stored.Listed -> JsonArray(stored.items.map(::write))
        is Stored.Record -> write(stored)
        // Nothing a save writes is unreadable; a value read as one and written again is written as nothing.
        Stored.None, Stored.Unreadable -> JsonNull
    }

    fun write(record: Stored.Record): JsonObject = JsonObject(record.fields.mapValues { (_, stored) -> write(stored) })

    // The JSON reader refuses text nested deeper than 400, so reading it again goes no deeper.
    fun read(json: JsonObject): Stored.Record = Stored.Record(json.mapValues { (_, element) -> read(element) })

    private fun read(json: JsonElement): Stored = when (json) {
        is JsonObject -> read(json)
        is JsonArray -> Stored.Listed(json.map(::read))
        is JsonPrimitive -> primitive(json)
    }

    private fun primitive(json: JsonPrimitive): Stored = when {
        json is JsonNull -> Stored.None
        json.isString -> Stored.Text(json.content)
        else -> json.booleanOrNull?.let { Stored.Truth(it) } ?: whole(json.content)
    }

    // Written as digits, or with a fraction or an exponent that comes out whole, and no further from 0 than a double
    // holds every whole number, so reading it as one loses nothing.
    private fun whole(number: String): Stored =
        number.toDoubleOrNull()?.takeIf { it.isWhole() }?.toLong()?.takeIf { it in -EXACT..EXACT }?.let { Stored.Whole(it) }
            ?: Stored.Unreadable

    /** The furthest from 0 a whole number is read: 2^53 - 1, the last a double holds exactly. */
    private const val EXACT = 9_007_199_254_740_991L
}

// Neither an infinity nor NaN leaves 0 over.
internal fun Double.isWhole(): Boolean = this % 1.0 == 0.0
