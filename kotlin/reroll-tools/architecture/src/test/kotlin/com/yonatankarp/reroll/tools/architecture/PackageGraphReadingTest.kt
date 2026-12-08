package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// How a source file is read: the package it declares, and the names of ours its code mentions, outside comments and
// what text in quotes holds.
class PackageGraphReadingTest {
    @Test
    fun `an import refers to the longest package it starts with`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "import $ROOT.inn.kitchen.oven.Bread"),
                aSourceFile("inn.kitchen", ""),
                aSourceFile("inn.kitchen.oven", ""),
            ),
        )
        val expected = setOf("$ROOT.inn.kitchen.oven")

        // When
        val actual = PackageGraph(inn).packageEdges.getValue("$ROOT.inn.hall")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fully qualified name in code is a reference`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "val bread = $ROOT.inn.kitchen.Bread()"),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = setOf("$ROOT.inn.kitchen")

        // When
        val actual = PackageGraph(inn).packageEdges.getValue("$ROOT.inn.hall")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name in a comment is no reference`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "// like $ROOT.inn.kitchen.Bread\n/** see\n * [$ROOT.inn.kitchen.Bread] */"),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = emptySet<String>()

        // When
        val actual = PackageGraph(inn).packageEdges.getValue("$ROOT.inn.hall")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name after a comment on its line or split across lines is a reference`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "/* fresh */ import $ROOT.inn.kitchen.Bread"),
                aSourceFile("inn.yard", "import $ROOT.inn\n    .kitchen.Bread"),
                aSourceFile("inn.stable", "val bread = $ROOT.inn\n    .kitchen\n    .Bread()"),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = List(3) { setOf("$ROOT.inn.kitchen") }

        // When
        val graph = PackageGraph(inn)
        val actual = listOf("hall", "yard", "stable").map { graph.packageEdges.getValue("$ROOT.inn.$it") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a comment inside a comment hides a name and a comment mark inside text or a character hides none`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "/* outer /* inner */ still $ROOT.inn.kitchen.Bread */"),
                aSourceFile(
                    "inn.yard",
                    "val sign = \"http://inn/*\"; val slash = '/'; val star = '*'; val bread = $ROOT.inn.kitchen.Bread()",
                ),
                aSourceFile("inn.stable", "val sign = \"\"\"a \\\" // \"\"\"; val bread = $ROOT.inn.kitchen.Bread()"),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = listOf(emptySet(), setOf("$ROOT.inn.kitchen"), setOf("$ROOT.inn.kitchen"))

        // When
        val graph = PackageGraph(inn)
        val actual = listOf("hall", "yard", "stable").map { graph.packageEdges.getValue("$ROOT.inn.$it") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text in quotes ends only at its own closing quote`() {
        // Given
        val bread = "val bread = $ROOT.inn.kitchen.Bread()"
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "val sign = \"a \\\" // \"; $bread"),
                aSourceFile("inn.yard", "val path = \"\"\"C:\\\"\"\"; $bread"),
                aSourceFile("inn.stable", "val sign = \"\"\"a\"b // c\"\"\"; $bread"),
                aSourceFile("inn.porch", "val quote = '\"'; val tick = '\\''; $bread"),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = List(4) { setOf("$ROOT.inn.kitchen") }

        // When
        val graph = PackageGraph(inn)
        val actual = listOf("hall", "yard", "stable", "porch").map { graph.packageEdges.getValue("$ROOT.inn.$it") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line comment hides only the rest of its line`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "// fresh today\nval bread = $ROOT.inn.kitchen.Bread()"),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = setOf("$ROOT.inn.kitchen")

        // When
        val actual = PackageGraph(inn).packageEdges.getValue("$ROOT.inn.hall")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a comment between two words keeps them apart`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "fun bread(): Any { return/* fresh */$ROOT.inn.kitchen.Bread() }"),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = setOf("$ROOT.inn.kitchen")

        // When
        val actual = PackageGraph(inn).packageEdges.getValue("$ROOT.inn.hall")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file is of the package it declares on its own line after its annotations`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                "@file:Suppress(\"package naming\")\n\npackage $ROOT.inn.hall\n\nimport $ROOT.inn.kitchen.Bread\n",
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = setOf("$ROOT.inn.kitchen")

        // When
        val actual = PackageGraph(inn).packageEdges.getValue("$ROOT.inn.hall")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package written in text before the declaration is not the files`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                "@file:Suppress(\"\"\"\npackage $ROOT.inn.cellar\n\"\"\")\npackage $ROOT.inn.hall\n\nimport $ROOT.inn.kitchen.Bread\n",
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = mapOf("$ROOT.inn.hall" to setOf("$ROOT.inn.kitchen"), "$ROOT.inn.kitchen" to emptySet())

        // When
        val actual = PackageGraph(inn).packageEdges

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name only in text is no reference`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "val note = \"see $ROOT.inn.kitchen.Bread\""),
                aSourceFile("inn.yard", "val note = \"\"\"\nimport $ROOT.inn.kitchen.Bread\n\"\"\""),
                aSourceFile("inn.stable", "val note = \"\$bread and $ROOT.inn.kitchen.Bread\""),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = List(3) { emptySet<String>() }

        // When
        val graph = PackageGraph(inn)
        val actual = listOf("hall", "yard", "stable").map { graph.packageEdges.getValue("$ROOT.inn.$it") }

        // Then
        assertEquals(expected, actual)
    }

    // In plain text, in raw text, after a lambda holding text in a template, and right after another template.
    @Test
    fun `a name in the code of a template is a reference wherever the template stands`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "val note = \"fresh \${$ROOT.inn.kitchen.Bread()} today\""),
                aSourceFile("inn.yard", "val note = \"\"\"fresh \${$ROOT.inn.kitchen.Bread()}\"\"\""),
                aSourceFile("inn.stable", "val note = \"\${run { \"a\" }.let { $ROOT.inn.kitchen.Bread() }}\""),
                aSourceFile("inn.porch", "val note = \"\${bread}\${$ROOT.inn.kitchen.Bread()}\""),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = List(4) { setOf("$ROOT.inn.kitchen") }

        // When
        val graph = PackageGraph(inn)
        val actual = listOf("hall", "yard", "stable", "porch").map { graph.packageEdges.getValue("$ROOT.inn.$it") }

        // Then
        assertEquals(expected, actual)
    }

    // A template holding an escaped quote, and one holding a closing brace in text.
    @Test
    fun `a comment mark in text after a template opens no comment`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "val quote = \"\${\"\\\"\"}/*\"\nval bread = $ROOT.inn.kitchen.Bread()"),
                aSourceFile("inn.yard", "val brace = \"\${\"}\"}/*\"\nval bread = $ROOT.inn.kitchen.Bread()"),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = List(2) { setOf("$ROOT.inn.kitchen") }

        // When
        val graph = PackageGraph(inn)
        val actual = listOf("hall", "yard").map { graph.packageEdges.getValue("$ROOT.inn.$it") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `raw text closes on the last three of a run of quotes`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "val said = \"\"\"\"fresh\"\"\"\"; val bread = $ROOT.inn.kitchen.Bread()"),
                aSourceFile("inn.kitchen", ""),
            ),
        )
        val expected = setOf("$ROOT.inn.kitchen")

        // When
        val actual = PackageGraph(inn).packageEdges.getValue("$ROOT.inn.hall")

        // Then
        assertEquals(expected, actual)
    }
}
