package com.yonatankarp.reroll.importer.json

import com.yonatankarp.reroll.importer.value.Value
import kotlin.test.Test
import kotlin.test.assertEquals

// A value written as JSON, as a library's index and the glossary are.
class JsonTextTest {
    @Test
    fun `a mapping lists its index names first in number order then the rest as given`() {
        // Given
        val names = listOf("name", "10", "2", "01", "4294967295", "4294967294")
        val glossary = Value.Mapping(names.map { it to Value.Flag(true) })
        val expected = """
            {
              "2": true,
              "10": true,
              "4294967294": true,
              "name": true,
              "01": true,
              "4294967295": true
            }
        """.trimIndent()

        // When
        val actual = jsonText(glossary)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nested values are indented a level each and empty ones close on their line`() {
        // Given
        val index = Value.Mapping(
            listOf(
                "entries" to Value.Sequence(listOf(Value.Sequence(emptyList()), Value.Mapping(emptyList()), Value.Null)),
                "found" to Value.Flag(false),
                "plugin" to Value.Text("a-book"),
            ),
        )
        val expected = """
            {
              "entries": [
                [],
                {},
                null
              ],
              "found": false,
              "plugin": "a-book"
            }
        """.trimIndent()

        // When
        val actual = jsonText(index)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text escapes its quotes backslashes controls and lone surrogates and keeps the rest`() {
        // Given
        val text = Value.Text("say \"hi\"\\ \n\t\b\u000C\r\u0001\u001F\u007F\u2028 café \uD83D\uDC09 \uD800 x \uDC00")
        val expected = "\"say \\\"hi\\\"\\\\ \\n\\t\\b\\f\\r\\u0001\\u001f\u007F\u2028 café \uD83D\uDC09 \\ud800 x \\udc00\""

        // When
        val actual = jsonText(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `numbers are written in their fewest digits and one not finite is null`() {
        // Given
        val numbers = listOf(1.0, 0.125, -0.0, 1e21, 1e20, 1.5e-7, 1.2e-6, 123456789.5, 0.000001, 5e-324, -1.5e300, 0.1 + 0.2, Double.NaN)
        val expected = listOf(
            "1", "0.125", "0", "1e+21", "100000000000000000000", "1.5e-7", "0.0000012", "123456789.5", "0.000001", "5e-324",
            "-1.5e+300", "0.30000000000000004", "null",
        )

        // When
        val actual = numbers.map { jsonText(Value.Number(it)) }

        // Then
        assertEquals(expected, actual)
    }
}
