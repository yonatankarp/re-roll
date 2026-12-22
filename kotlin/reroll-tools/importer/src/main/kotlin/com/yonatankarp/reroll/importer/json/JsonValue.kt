package com.yonatankarp.reroll.importer.json

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The value [text] writes as strict JSON, as `JSON.parse` reads it: literals in lower case only, no control character
 * written as it is inside a string, and a name given twice taking its last value; null where it is not JSON.
 */
fun jsonValue(text: String): Value? = try {
    valueOf(Json.parseToJsonElement(text.also { require(!rawControlInString(it)) }))
} catch (_: SerializationException) {
    null
} catch (_: IllegalArgumentException) {
    null
}

// Whether a control character is written as it is inside a string, which JSON refuses and kotlinx-serialization reads.
private fun rawControlInString(text: String): Boolean {
    var inString = false
    var escaped = false
    for (char in text) {
        when {
            escaped -> escaped = false
            inString && char == '\\' -> escaped = true
            char == '"' -> inString = !inString
            inString && char < ' ' -> return true
        }
    }
    return false
}

// A number as JSON writes it: no sign but a minus, no leading zero, digits on both sides of a point.
private val jsonNumber = JsRegex("""^-?(0|[1-9][0-9]*)(\.[0-9]+)?([eE][+-]?[0-9]+)?$""")

private fun valueOf(element: JsonElement): Value = when (element) {
    JsonNull -> Value.Null
    is JsonPrimitive -> when {
        element.isString -> Value.Text(element.content)
        element.content == "true" || element.content == "false" -> Value.Flag(element.content == "true")
        else -> Value.Number(requireNotNull(element.content.takeIf(jsonNumber::test)).toDouble())
    }
    is JsonArray -> Value.Sequence(element.map(::valueOf))
    is JsonObject -> Value.Mapping(element.entries.map { (name, item) -> name to valueOf(item) })
}
