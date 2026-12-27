package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonValue
import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// An encoding in the model's format told in plain English, as a reviewing model compares it with the book.
class EncodingWordsTest {
    private val described = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/model-draft/described.json")

    @Test
    fun `each encoding is told by who it affects its roll and what follows on each side of it`() {
        // Given
        val cases = (jsonValue(described.readText()) as? Value.Sequence)?.items.orEmpty().filterIsInstance<Value.Mapping>()
        val expected = cases.map { it.textAt("described") }

        // When
        val actual = cases.map { case -> case.mapAt("encoding")?.let(::describeEncoding) }

        // Then
        assertEquals(expected, actual)
    }
}
