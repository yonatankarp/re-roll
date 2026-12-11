package com.yonatankarp.reroll.blackbox

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A command read from the JSON a script writes: what it names, and what is refused, each refusal saying why.
class CommandJsonTest {
    @Test
    fun `a number names a choice by its place and a text by its id or label`() {
        // Given
        val written = listOf("2", "\"2\"", """{"choose": 2}""")
        val expected = listOf(Command.Choose(Pick.Place(2.0)), Command.Choose(Pick.Text("2")), Command.Choose(Pick.Place(2.0)))

        // When
        val actual = written.map { commandOf(Json.parseToJsonElement(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restart with a null seed starts from the seed it is given`() {
        // Given
        val expected = Command.Restart("fresh")

        // When
        val actual = commandOf(Json.parseToJsonElement("""{"restart": null}""")) { "fresh" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what no command is written as is refused saying what is wrong`() {
        // Given
        val written = listOf(
            """{"bad": 1}""",
            """{"save": "a", "load": "b"}""",
            """{"act": []}""",
            """{"saves": false}""",
            """{"load": 1}""",
            """{"save": ""}""",
            "true",
            "[1]",
            """{"restart": null}""",
        )
        val expected = listOf(
            "No command is named bad",
            """A command is an object of one key, not {"save":"a","load":"b"}""",
            "act is a list of at least one option id, not []",
            "saves is written true, not false",
            "load is a text, not 1",
            "save names a save, not an empty text",
            "A choice is a number or a text, not true",
            "A command is a choice or an object, not a list: [1]",
            "A restart needs a seed",
        )

        // When
        val actual = written.map { assertFailsWith<IllegalArgumentException> { commandOf(Json.parseToJsonElement(it)) }.message }

        // Then
        assertEquals(expected, actual)
    }
}
