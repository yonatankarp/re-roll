package com.yonatankarp.reroll.importer.json

import kotlin.test.Test
import kotlin.test.assertEquals

// A model's answer read as strict JSON, and a value written back on one line as a request sends it.
class JsonValueTest {
    @Test
    fun `strict JSON is read with a name given twice taking its last value in its first place`() {
        // Given
        val answers = listOf("""{"b":1,"a":[true,null,"x",2.5],"b":3}""", """ "hello" """, "[1e3, -0.5, -0, 1E+2]")
        val expected = listOf("""{"b":3,"a":[true,null,"x",2.5]}""", "\"hello\"", "[1000,-0.5,0,100]")

        // When
        val actual = answers.map { jsonValue(it)?.let(::jsonLine) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that is not strict JSON is none`() {
        // Given
        val answers = listOf("hello", """{"x":1,}""", "{}x", "", "{a:1}", "[01]", "[+1]", "[Infinity]", "[NaN]", "[1.]", "[.5]", "[tru]")
        val expected = List(answers.size) { null }

        // When
        val actual = answers.map(::jsonValue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a literal in another case or a control character inside a string is not strict JSON`() {
        // Given
        val answers = listOf("TRUE", "[True]", "[FALSE]", "\"a\nb\"", "\"a\tb\"", "[\"\u0000\"]")
        val expected = List(answers.size) { null }

        // When
        val actual = answers.map(::jsonValue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an escaped quote keeps its string open and a line break after it and outside strings is told apart`() {
        // Given
        val answers = listOf("[\"\\\"\",\n1]", "[\"\\\\\",\"a\nb\"]")
        val expected = listOf("[\"\\\"\",1]", null)

        // When
        val actual = answers.map { jsonValue(it)?.let(::jsonLine) }

        // Then
        assertEquals(expected, actual)
    }
}
