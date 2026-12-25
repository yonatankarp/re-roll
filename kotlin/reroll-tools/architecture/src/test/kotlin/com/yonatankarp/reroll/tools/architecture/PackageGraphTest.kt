package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The packages and modules the sources refer to, and what of it is refused.
class PackageGraphTest {
    private companion object {
        const val THE_ENCODINGS = "[reroll-adapters/input/blackbox, reroll-adapters/input/bot, reroll-adapters/input/ui-compose, reroll-adapters/output/content-yaml, reroll-adapters/output/github-releases, reroll-adapters/output/github-store, reroll-adapters/output/save-json, reroll-tools/importer]"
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
        val expected = listOf(
            "A cycle between packages: $ROOT.inn.cellar <-> $ROOT.inn.hall <-> $ROOT.inn.kitchen",
        )

        // When
        val actual = PackageGraph(inn).violations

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
        val expected = listOf(
            "A cycle between modules: town/inn <-> town/market",
        )

        // When
        val actual = PackageGraph(town).violations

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
            "reroll-application/usecase" to listOf(aSourceFile("application.usecase", "")),
            "reroll-application/port" to listOf(aSourceFile("application.port.output", "")),
            "reroll-adapters/output/inn" to listOf(
                aSourceFile("inn.hall", "import $ROOT.application.port.output.Shelf"),
                aSourceFile("inn.cellar", "import $ROOT.application.usecase.Tap"),
            ),
            "reroll-adapters/input/bard" to listOf(aSourceFile("bard.song", "val tap = $ROOT.application.usecase.Tap()")),
        )
        // The driving adapter, held to the driving ports, breaks that rule too.
        val expected = listOf(
            "An adapter reads the application's use cases, where it may read only its ports: " +
                "$ROOT.bard.song -> $ROOT.application.usecase; $ROOT.inn.cellar -> $ROOT.application.usecase",
            "A driving adapter may name only its own packages, the application's driving ports and what they name, " +
                "and the bot the kernel's dice: $ROOT.bard.song -> $ROOT.application.usecase",
        )

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter that reads the use cases after a comment or across lines is refused`() {
        // Given
        val game = mapOf(
            "reroll-application/usecase" to listOf(aSourceFile("application.usecase", "")),
            "reroll-adapters/output/inn" to listOf(
                aSourceFile("inn.cellar", "/* a note */ import $ROOT.application.usecase.Tap"),
                aSourceFile("inn.hall", "import $ROOT.application\n    .usecase.Tap"),
                aSourceFile("inn.yard", "fun tap(tap: $ROOT.application\n    .usecase.Tap) = tap"),
            ),
        )
        val expected = listOf(
            "An adapter reads the application's use cases, where it may read only its ports: " +
                "$ROOT.inn.cellar -> $ROOT.application.usecase; $ROOT.inn.hall -> $ROOT.application.usecase; " +
                "$ROOT.inn.yard -> $ROOT.application.usecase",
        )

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter that reads a package within the use cases module is refused`() {
        // Given
        val game = mapOf(
            "reroll-application/usecase" to listOf(aSourceFile("application.usecase", ""), aSourceFile("application.usecase.tables", "")),
            "reroll-adapters/output/inn" to listOf(aSourceFile("inn.cellar", "import $ROOT.application.usecase.tables.Tap")),
        )
        val expected = listOf(
            "An adapter reads the application's use cases, where it may read only its ports: " +
                "$ROOT.inn.cellar -> $ROOT.application.usecase.tables",
        )

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter may read the applications ports and a module outside the adapters its use cases`() {
        // Given
        val game = mapOf(
            "reroll-application/usecase" to listOf(aSourceFile("application.usecase", "")),
            "reroll-application/port" to listOf(aSourceFile("application.port.output", "")),
            "reroll-adapters/output/inn" to listOf(aSourceFile("inn.hall", "import $ROOT.application.port.output.Shelf")),
            "reroll-app/tavern" to listOf(aSourceFile("tavern", "import $ROOT.application.usecase.Tap")),
        )
        val expected = mapOf(
            "reroll-adapters/output/inn" to setOf("reroll-application/port"),
            "reroll-app/tavern" to setOf("reroll-application/usecase"),
            "reroll-application/port" to emptySet(),
            "reroll-application/usecase" to emptySet(),
        )

        // When
        val actual = PackageGraph(game).moduleEdges

        // Then
        assertEquals(expected, actual)
    }

    // The quote in the template's text, escaped, would end the text early if read as text's own quote.
    @Test
    fun `an adapter that reads the use cases after text whose template holds a quote is refused`() {
        // Given
        val game = mapOf(
            "reroll-application/usecase" to listOf(aSourceFile("application.usecase", "")),
            "reroll-adapters/output/inn" to listOf(
                aSourceFile(
                    "inn.cellar",
                    "internal val quote = \"\${\"\\\"\"}/*\"\ninternal val tap: Any = $ROOT.application.usecase.Tap::class",
                ),
            ),
        )
        val expected = listOf(
            "An adapter reads the application's use cases, where it may read only its ports: " +
                "$ROOT.inn.cellar -> $ROOT.application.usecase",
        )

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save adapter that names kotlinx serialization is refused`() {
        // Given
        val game = mapOf(
            "reroll-adapters/output/save" to listOf(
                aSourceFile("save.record", "import kotlinx.serialization.json.JsonObject"),
                aSourceFile("save.run", "val json = kotlinx\n    .serialization.json.Json"),
            ),
        )
        val expected = listOf(
            "Only $THE_ENCODINGS may name a serialization library: " +
                "$ROOT.save.record -> kotlinx.serialization; $ROOT.save.run -> kotlinx.serialization",
        )

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system that names snakeyaml is refused`() {
        // Given
        val game = mapOf(
            "reroll-plugins/tavern" to listOf(aSourceFile("tavern.menu", "import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings")),
        )
        val expected = listOf(
            "Only $THE_ENCODINGS may name a serialization library: " +
                "$ROOT.tavern.menu -> it.krzeminski.snakeyaml",
        )

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the yaml content adapter the json save format the bots command line the black box and the importer may name a serialization library`() {
        // Given
        val game = mapOf(
            "reroll-adapters/output/content-yaml" to listOf(aSourceFile("yaml.plugin", "import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings")),
            "reroll-adapters/output/save-json" to listOf(aSourceFile("json.save", "import kotlinx.serialization.json.Json")),
            "reroll-adapters/input/bot" to listOf(aSourceFile("bot", "import kotlinx.serialization.json.JsonObject")),
            "reroll-adapters/input/blackbox" to listOf(aSourceFile("blackbox", "import kotlinx.serialization.json.JsonElement")),
            "reroll-tools/importer" to listOf(aSourceFile("importer.yaml", "import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings")),
        )
        val expected = mapOf(
            "reroll-adapters/input/blackbox" to emptySet<String>(),
            "reroll-adapters/input/bot" to emptySet(),
            "reroll-adapters/output/content-yaml" to emptySet(),
            "reroll-adapters/output/save-json" to emptySet(),
            "reroll-tools/importer" to emptySet(),
        )

        // When
        val actual = PackageGraph(game).moduleEdges

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the compose ui may name kotlinx serialization for its routes`() {
        // Given
        val game = mapOf(
            "reroll-adapters/input/ui-compose" to listOf(aSourceFile("ui.frame", "import kotlinx.serialization.Serializable")),
        )
        val expected = mapOf("reroll-adapters/input/ui-compose" to emptySet<String>())

        // When
        val actual = PackageGraph(game).moduleEdges

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a module whose comments and text alone name a serialization library is not refused`() {
        // Given
        val game = mapOf(
            "reroll-adapters/output/save" to listOf(
                aSourceFile("save.record", "// not kotlinx.serialization\nval note = \"written with snakeyaml\""),
            ),
        )
        val expected = mapOf("reroll-adapters/output/save" to emptySet<String>())

        // When
        val actual = PackageGraph(game).moduleEdges

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter whose text alone names the use cases is not refused`() {
        // Given
        val game = mapOf(
            "reroll-application/usecase" to listOf(aSourceFile("application.usecase", "")),
            "reroll-adapters/output/inn" to listOf(aSourceFile("inn.cellar", "val note = \"import $ROOT.application.usecase.Tap\"")),
        )
        val expected = mapOf("reroll-adapters/output/inn" to emptySet<String>(), "reroll-application/usecase" to emptySet())

        // When
        val actual = PackageGraph(game).moduleEdges

        // Then
        assertEquals(expected, actual)
    }
}
