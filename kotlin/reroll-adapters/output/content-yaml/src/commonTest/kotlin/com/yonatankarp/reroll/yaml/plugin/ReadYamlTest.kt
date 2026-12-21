package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// A YAML text read from outside a plugin's files, as the importer reads a draft it has written.
class ReadYamlTest {
    @Test
    fun `a document is read as a plugin's files are`() {
        // Given
        val expected = listOf("name" to Yaml.Text("Ember Imp"), "hp" to Yaml.Number(9.0))

        // When
        val actual = (readYaml("name: Ember Imp\nhp: 9\n") as? Yaml.Mapping)?.entries

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text that is not one document is nothing`() {
        // Given
        val expected = null

        // When
        val actual = readYaml("a: [unclosed\n")

        // Then
        assertEquals(expected, actual)
    }
}
