package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The edges refused between modules by their place: a rule system beyond the kernel, the JSON save format named
// anywhere but a composition root, and the harness or a test rule system named by a composition root that ships.
class PackageGraphEdgesTest {
    private companion object {
        const val BEYOND_THE_KERNEL = "A rule system may name only its own packages and the kernel's: "
        const val INTO_JSON = "Only a composition root (a module under reroll-app/) may name the JSON save format: "
        const val INTO_TESTS = "Only the harness (reroll-app/headless) may name itself or a test rule system: "
    }

    /** The game around a rule system: the kernel, the story, the ports, the save adapter and the JSON save format. */
    private fun aGameWith(vararg modules: Pair<String, List<String>>) = mapOf(
        "reroll-domain/kernel" to listOf(aSourceFile("kernel.dice", "")),
        "reroll-domain/story" to listOf(aSourceFile("story.scene", "")),
        "reroll-application/port" to listOf(aSourceFile("application.port.output", "")),
        "reroll-adapters/output/save" to listOf(aSourceFile("save.record", "")),
        "reroll-adapters/output/save-json" to listOf(aSourceFile("json.save", "import $ROOT.save.record.Stored")),
    ) + modules

    @Test
    fun `a rule system may name its own packages and the kernels`() {
        // Given
        val game = aGameWith(
            "reroll-plugins/tavern" to listOf(
                aSourceFile("tavern.menu", "import $ROOT.kernel.dice.Die\nimport $ROOT.tavern.cellar.Barrel"),
                aSourceFile("tavern.cellar", ""),
            ),
        )
        val expected = setOf("reroll-domain/kernel")

        // When
        val actual = PackageGraph(game).moduleEdges.getValue("reroll-plugins/tavern")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system that names another domain module is refused`() {
        // Given
        val game = aGameWith("reroll-plugins/tavern" to listOf(aSourceFile("tavern.menu", "import $ROOT.story.scene.Scene")))
        val expected = "$BEYOND_THE_KERNEL$ROOT.tavern.menu -> $ROOT.story.scene"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system that names the application is refused`() {
        // Given
        val game = aGameWith("reroll-plugins/tavern" to listOf(aSourceFile("tavern.menu", "import $ROOT.application.port.output.SaveStore")))
        val expected = "$BEYOND_THE_KERNEL$ROOT.tavern.menu -> $ROOT.application.port.output"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system that names an adapter across lines in code is refused`() {
        // Given
        val game = aGameWith("reroll-plugins/tavern" to listOf(aSourceFile("tavern.ledger", "val kept: $ROOT.save\n    .record.Stored? = null")))
        val expected = "$BEYOND_THE_KERNEL$ROOT.tavern.ledger -> $ROOT.save.record"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter that names the json save format is refused`() {
        // Given
        val game = aGameWith("reroll-adapters/output/tavern-files" to listOf(aSourceFile("tavern.files", "import $ROOT.json.save.JsonSaveFormat")))
        val expected = "$INTO_JSON$ROOT.tavern.files -> $ROOT.json.save"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a test rule systems files that name the json save format are refused`() {
        // Given
        val game = aGameWith("reroll-fixtures/tavern-files" to listOf(aSourceFile("fixtures.tavern", "val format = $ROOT.json.save.JsonSaveFormat()")))
        val expected = "$INTO_JSON$ROOT.fixtures.tavern -> $ROOT.json.save"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a composition root may name the json save format`() {
        // Given
        val game = aGameWith("reroll-app/tavern" to listOf(aSourceFile("tavern", "import $ROOT.json.save.JsonSaveFormat")))
        val expected = setOf("reroll-adapters/output/save-json")

        // When
        val actual = PackageGraph(game).moduleEdges.getValue("reroll-app/tavern")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shipped composition root that names a test rule system is refused`() {
        // Given
        val game = aGameWith(
            "reroll-fixtures/dice-game" to listOf(aSourceFile("fixtures.dice", "")),
            "reroll-app/tavern" to listOf(aSourceFile("tavern", "import $ROOT.fixtures.dice.DiceGame")),
        )
        val expected = "$INTO_TESTS$ROOT.tavern -> $ROOT.fixtures.dice"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shipped composition root that names the harness is refused`() {
        // Given
        val game = aGameWith(
            "reroll-app/headless" to listOf(aSourceFile("headless", "")),
            "reroll-app/tavern" to listOf(aSourceFile("tavern", "val seeds = $ROOT.headless.NumberedSeeds(\"night\")")),
        )
        val expected = "$INTO_TESTS$ROOT.tavern -> $ROOT.headless"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the harness may name a test rule system and a shipped composition root`() {
        // Given
        val game = aGameWith(
            "reroll-fixtures/dice-game" to listOf(aSourceFile("fixtures.dice", "")),
            "reroll-app/tavern" to listOf(aSourceFile("tavern", "")),
            "reroll-app/headless" to listOf(aSourceFile("headless", "import $ROOT.fixtures.dice.DiceGame\nimport $ROOT.tavern.Tap")),
        )
        val expected = setOf("reroll-app/tavern", "reroll-fixtures/dice-game")

        // When
        val actual = PackageGraph(game).moduleEdges.getValue("reroll-app/headless")

        // Then
        assertEquals(expected, actual)
    }
}
