package com.yonatankarp.reroll.dnd.save

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every key and every text in [json], however deep. */
private fun wordsIn(json: JsonElement): Set<String> = when (json) {
    is JsonObject -> json.keys + json.values.flatMap(::wordsIn)
    is JsonArray -> json.flatMap(::wordsIn).toSet()
    is JsonPrimitive -> if (json.isString) setOf(json.content) else emptySet()
}

// A save writes each value of a closed set by its name, so the golden save holds every one: a value renamed no longer
// reads it, and a value added is written in it before any player's save holds it.
class EveryNameSavedTest {
    @Test
    fun `the golden save names every value of each closed set a save writes by name`() {
        // Given
        val expected = emptyList<String>()
        val golden = wordsIn(Json.parseToJsonElement(EVERY_KIND_AS_JSON))

        // When
        val actual = EVERY_SET_WRITTEN_BY_NAME.flatten().filter { it.name !in golden }.map { "${it.declaringJavaClass.simpleName}.${it.name}" }

        // Then
        assertEquals(expected, actual)
    }
}
