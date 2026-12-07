package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PackageGraphTest {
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
    fun `a reference to its own package is no edge`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "import $ROOT.inn.hall.Bench"),
                aSourceFile("inn.hall", "class Bench"),
            ),
        )
        val expected = emptySet<String>()

        // When
        val actual = PackageGraph(inn).packageEdges.getValue("$ROOT.inn.hall")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reference to another modules package makes a module edge`() {
        // Given
        val town = mapOf(
            "town/inn" to listOf(aSourceFile("inn.hall", "import $ROOT.market.stall.Apple")),
            "town/market" to listOf(aSourceFile("market.stall", "")),
        )
        val expected = mapOf("town/inn" to setOf("town/market"), "town/market" to emptySet())

        // When
        val actual = PackageGraph(town).moduleEdges

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cycle between packages is refused with the packages in it`() {
        // Given
        val inn = mapOf(
            "inn" to listOf(
                aSourceFile("inn.hall", "import $ROOT.inn.kitchen.Bread"),
                aSourceFile("inn.kitchen", "import $ROOT.inn.cellar.Barrel"),
                aSourceFile("inn.cellar", "import $ROOT.inn.hall.Bench"),
                aSourceFile("inn.yard", "import $ROOT.inn.hall.Bench"),
            ),
        )
        val expected = "A cycle between packages: $ROOT.inn.cellar <-> $ROOT.inn.hall <-> $ROOT.inn.kitchen"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(inn) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cycle between modules is refused even when no packages form one`() {
        // Given
        val town = mapOf(
            "town/inn" to listOf(
                aSourceFile("inn.hall", "import $ROOT.market.stall.Apple"),
                aSourceFile("inn.cellar", ""),
            ),
            "town/market" to listOf(
                aSourceFile("market.stall", ""),
                aSourceFile("market.cart", "import $ROOT.inn.cellar.Barrel"),
            ),
        )
        val expected = "A cycle between modules: town/inn <-> town/market"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(town) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package declared by two modules is refused`() {
        // Given
        val town = mapOf(
            "town/inn" to listOf(aSourceFile("inn.hall", "")),
            "town/market" to listOf(aSourceFile("inn.hall", "")),
        )
        val expected = "Package $ROOT.inn.hall is declared in [town/inn, town/market]"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(town) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter that reads the applications use cases is refused`() {
        // Given
        val game = mapOf(
            "application" to listOf(aSourceFile("application.usecase", ""), aSourceFile("application.port.output", "")),
            "adapters/output/inn" to listOf(
                aSourceFile("inn.hall", "import $ROOT.application.port.output.Shelf"),
                aSourceFile("inn.cellar", "import $ROOT.application.usecase.Tap"),
            ),
            "adapters/input/bard" to listOf(aSourceFile("bard.song", "val tap = $ROOT.application.usecase.Tap()")),
        )
        val expected = "An adapter reads the application's use cases, where it may read only its ports: " +
            "$ROOT.bard.song -> $ROOT.application.usecase; $ROOT.inn.cellar -> $ROOT.application.usecase"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter that reads the use cases after a comment or across lines is refused`() {
        // Given
        val game = mapOf(
            "application" to listOf(aSourceFile("application.usecase", "")),
            "adapters/output/inn" to listOf(
                aSourceFile("inn.cellar", "/* a note */ import $ROOT.application.usecase.Tap"),
                aSourceFile("inn.hall", "import $ROOT.application\n    .usecase.Tap"),
                aSourceFile("inn.yard", "fun tap(tap: $ROOT.application\n    .usecase.Tap) = tap"),
            ),
        )
        val expected = "An adapter reads the application's use cases, where it may read only its ports: " +
            "$ROOT.inn.cellar -> $ROOT.application.usecase; $ROOT.inn.hall -> $ROOT.application.usecase; " +
            "$ROOT.inn.yard -> $ROOT.application.usecase"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter may read the applications ports and a module outside the adapters its use cases`() {
        // Given
        val game = mapOf(
            "application" to listOf(aSourceFile("application.usecase", ""), aSourceFile("application.port.output", "")),
            "adapters/output/inn" to listOf(aSourceFile("inn.hall", "import $ROOT.application.port.output.Shelf")),
            "app/tavern" to listOf(aSourceFile("tavern", "import $ROOT.application.usecase.Tap")),
        )
        val expected = mapOf(
            "adapters/output/inn" to setOf("application"),
            "app/tavern" to setOf("application"),
            "application" to emptySet(),
        )

        // When
        val actual = PackageGraph(game).moduleEdges

        // Then
        assertEquals(expected, actual)
    }
}
