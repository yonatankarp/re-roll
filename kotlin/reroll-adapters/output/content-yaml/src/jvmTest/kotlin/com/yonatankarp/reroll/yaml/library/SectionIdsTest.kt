package com.yonatankarp.reroll.yaml.library

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's record of its section ids: where an id an earlier save had leads now.
class SectionIdsTest {
    private val record = SectionIds(
        ids = listOf("0002-moss", "0002-moss#cellar", "0003-gate", "0004-tower#roof"),
        aliases = mapOf("0001-moss" to "0002-moss", "0001-moss#well" to "0003-gate", "0007-spire" to "0004-tower"),
    )

    @Test
    fun `an id leads to itself, its alias, or its file's alias with its anchor`() {
        // Given
        val asked = listOf("0002-moss#cellar", "0001-moss", "0001-moss#well", "0001-moss#cellar", "0007-spire#roof")
        val expected = listOf("0002-moss#cellar", "0002-moss", "0003-gate", "0002-moss#cellar", "0004-tower#roof")

        // When
        val actual = asked.map(record::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id no heading and no alias has leads nowhere`() {
        // Given
        val asked = listOf("0001-moss#attic", "0009-gone", "0009-gone#cellar", "0002-moss#attic")
        val expected = listOf<String?>(null, null, null, null)

        // When
        val actual = asked.map(record::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record is read from its json and anything else is none`() {
        // Given
        val written = """{"ids": ["0002-moss", "0002-moss#cellar"], "aliases": {"0001-moss": "0002-moss"}}"""
        val expected = listOf<Any?>(listOf("0002-moss", "0002-moss#cellar") to mapOf("0001-moss" to "0002-moss"), null, null, null)

        // When
        val actual = listOf(written, "{ not json", """{"ids": ["a"]}""", """{"ids": [["a"]], "aliases": {}}""")
            .map { SectionIds.of(it)?.let { read -> read.ids to read.aliases } }

        // Then
        assertEquals(expected, actual)
    }
}
