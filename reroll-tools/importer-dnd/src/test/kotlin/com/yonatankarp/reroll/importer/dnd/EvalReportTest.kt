package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readJsonValue
import kotlin.test.Test
import kotlin.test.assertEquals

// The numbers and values of the evaluation's report, written as the oracle's JavaScript wrote them.
class EvalReportTest {
    @Test
    fun `a number is fixed from its exact binary value, as toFixed fixes it`() {
        // Given
        val expected = listOf("0.1", "1.00", "3", "0.0")

        // When
        val actual = listOf(fixed(0.15, 1), fixed(1.005, 2), fixed(2.5, 0), fixed(0.0, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value is written in a line as a JavaScript string writes it`() {
        // Given
        val values = listOf(
            null, Value.Null, Value.Number(5.0), Value.Number(1.5e21), Value.Flag(true),
            Value.Sequence(listOf(Value.Text("a"), Value.Null, Value.Number(2.0))), Value.Mapping(emptyList()),
        )
        val expected = listOf("undefined", "null", "5", "1.5e+21", "true", "a,,2", "[object Object]")

        // When
        val actual = values.map(::jsString)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage with null dice and no type is shaped with its dice blank and its type undefined`() {
        // Given
        val activation = readJsonValue("""{"resolution":{"kind":"attack","damage":[{"amount":{"dice":null}}]}}""") as Value.Mapping
        val expected = "{\"targeting\":\"creatures\",\"count\":null,\"side\":null,\"resolution\":\"attack\",\"damage\":[\" undefined\"],\"ability\":null,\"onSuccessDamage\":null,\"effects\":[]}"

        // When
        val actual = SpellShape.of(activation).json()

        // Then
        assertEquals(expected, actual)
    }
}
