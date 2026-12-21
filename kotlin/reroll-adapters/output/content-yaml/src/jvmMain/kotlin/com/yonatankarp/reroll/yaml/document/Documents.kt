package com.yonatankarp.reroll.yaml.document

import it.krzeminski.snakeyaml.engine.kmp.api.Load
import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The maps, lists and values [text] holds, written in YAML or JSON; throws where it is neither. */
fun documentOf(text: String): Any? = Load(LoadSettings()).loadOne(text)

private val PRETTY = Json { prettyPrint = true }

/** [value], of maps, lists, strings and numbers, written as JSON a line to each entry. */
fun jsonText(value: Any): String = PRETTY.encodeToString(JsonElement.serializer(), element(value)) + "\n"

private fun element(value: Any?): JsonElement = when (value) {
    null -> JsonNull
    is Map<*, *> -> JsonObject(value.entries.associate { it.key.toString() to element(it.value) })
    is List<*> -> JsonArray(value.map(::element))
    is Number -> JsonPrimitive(value)
    is Boolean -> JsonPrimitive(value)
    else -> JsonPrimitive(value.toString())
}
