package com.yonatankarp.reroll.importer.yaml

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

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
}
