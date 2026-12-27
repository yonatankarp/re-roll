package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// A name in backticks may hold a quote, which opens no text there: the code after it is still read.
class PackageGraphBackticksTest {
    private fun refersAfter(names: String): Set<String> {
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "$names\nprivate val tap: Any = $ROOT.inn.cellar.Tap::class\n"),
                aSourceFile("inn.cellar", ""),
                aSourceFile("inn.stable", ""),
            ),
        )
        return PackageGraph(inn).packageEdges.getValue("$ROOT.inn.hall")
    }

    @Test
    fun `a name in backticks holding an apostrophe opens no character`() {
        // Given
        val expected = setOf("$ROOT.inn.cellar")

        // When
        val actual = refersAfter("private val `don't` = 1\nprivate val `won't` = 2")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name in backticks holding a double quote opens no text`() {
        // Given
        val expected = setOf("$ROOT.inn.cellar")

        // When
        val actual = refersAfter("private val `a\"` = 1\nprivate val `b\"` = 2")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a function named in backticks with an apostrophe opens no character`() {
        // Given
        val expected = setOf("$ROOT.inn.cellar")

        // When
        val actual = refersAfter("private fun `it's played`() = 1")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an apostrophe in backticks before a character in quotes leaves that character whole`() {
        // Given
        val expected = setOf("$ROOT.inn.cellar")

        // When
        val actual = refersAfter("private fun `don't`() = 'x'")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package named in backticks is read without them`() {
        // Given
        val expected = setOf("$ROOT.inn.cellar", "$ROOT.inn.stable")

        // When
        val actual = refersAfter("import $ROOT.`inn`.`stable`.Horse")

        // Then
        assertEquals(expected, actual)
    }
}
