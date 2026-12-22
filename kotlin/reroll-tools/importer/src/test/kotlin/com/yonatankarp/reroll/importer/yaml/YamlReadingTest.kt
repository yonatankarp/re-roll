package com.yonatankarp.reroll.importer.yaml

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

// A YAML document read back as a value, as approve reads drafts and rules files.
class YamlReadingTest {
    private val yaml = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/yaml")

    // Each plain form of null, flag and number YAML 1.2's core schema has, and ones it does not (yes, 1_000, 0b101,
    // 0o8); quoted and block text; names that are numbers, null or a flag written as text, a name given twice keeping
    // its first place and its last value, and << an ordinary name.
    @Test
    fun `a document reads as its values in the core schema's forms`() {
        // Given
        val expected = yaml.resolve("forms.json").readText()

        // When
        val actual = jsonText(readYamlValue(yaml.resolve("forms.yaml").readText()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an alias reads as the very value its anchor names`() {
        // Given
        val document = readYamlValue(yaml.resolve("forms.yaml").readText()) as? Value.Mapping
        val expected = document?.entries?.first { it.first == "shared" }?.second

        // When
        val actual = document?.entries?.first { it.first == "again" }?.second

        // Then
        assertSame(expected, actual)
    }

    // A name given twice in book data is a mistake to fix, so the file is refused, as deep in it as the name is; a
    // number and its text are two names, and so are null and the empty text.
    @Test
    fun `a mapping that gives one name twice is refused`() {
        // Given
        val expected = listOf(
            "Map keys must be unique at line 2, column 1",
            "Map keys must be unique at line 3, column 3",
            "Map keys must be unique at line 2, column 1",
            "{\n  \"1\": \"y\"\n}",
            "{\n  \"\": \"y\"\n}",
        )

        // When
        val actual = listOf("a: 1\na: 2\n", "outer:\n  b: 1\n  b: 2\n", "0x1: a\n1: b\n", "1: x\n\"1\": y\n", "~: x\n\"\": y\n").map { text ->
            runCatching { jsonText(readYamlValue(text)) }.getOrElse { it.message.orEmpty() }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a JSON document that gives one name twice keeps its first place and its last value`() {
        // Given
        val text = """{"a": 1, "b": {"c": 2, "c": 3}, "a": [4]}"""
        val expected = "{\n  \"a\": [\n    4\n  ],\n  \"b\": {\n    \"c\": 3\n  }\n}"

        // When
        val actual = jsonText(readJsonValue(text))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a JSON document that is not one is refused saying where`() {
        // Given
        val text = """{"a": [1, }"""

        // When
        val actual = runCatching { readJsonValue(text) }.exceptionOrNull()

        // Then
        assertTrue(actual is IllegalArgumentException && "line 1" in actual.message.orEmpty(), actual.toString())
    }
}
