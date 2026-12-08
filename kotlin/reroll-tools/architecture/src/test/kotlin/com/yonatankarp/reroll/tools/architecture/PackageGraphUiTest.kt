package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// What the Compose UI's main code may name: the driving ports and what they name, its routes' serialization, and no
// desktop Java.
class PackageGraphUiTest {
    private companion object {
        const val UI = "reroll-adapters/input/ui-compose"
        const val BEYOND_THE_PORTS = "The UI may name only its own packages, the application's driving ports and what they name: "
        const val DESKTOP_JAVA = "The UI's shared code may not name the desktop's Java: "
    }

    /** The game below the UI: a driving port that names a run's turn, and a run's state, which no port names. */
    private fun aGameUnder(vararg ui: String) = mapOf(
        "reroll-application/port" to listOf(aSourceFile("application.port.input.play", "import $ROOT.run.turn.Step")),
        "reroll-domain/run" to listOf(aSourceFile("run.turn", ""), aSourceFile("run.state", "")),
        UI to ui.toList(),
    )

    @Test
    fun `the ui may name a driving port and what the port names`() {
        // Given
        val game = aGameUnder(
            aSourceFile("ui.shelf", "import $ROOT.application.port.input.play.Session\nimport $ROOT.run.turn.Step"),
        )
        val expected = setOf("reroll-application/port", "reroll-domain/run")

        // When
        val actual = PackageGraph(game).moduleEdges.getValue(UI)

        // Then
        assertEquals(expected, actual)
    }

    // The lines, choices and sheets a session carries are the driving ports' own, for a screen to draw.
    @Test
    fun `the ui may name what a session shows`() {
        // Given
        val game = aGameUnder(aSourceFile("ui.table", "import $ROOT.application.port.input.shown.Line")) + (
            "reroll-application/port" to listOf(
                aSourceFile("application.port.input.play", "import $ROOT.application.port.input.shown.Line"),
                aSourceFile("application.port.input.shown", ""),
            )
            )
        val expected = setOf("reroll-application/port")

        // When
        val actual = PackageGraph(game).moduleEdges.getValue(UI)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ui that names a runs state no port names is refused`() {
        // Given
        val game = aGameUnder(aSourceFile("ui.shelf", "import $ROOT.run.state.GameState"))
        val expected = "$BEYOND_THE_PORTS$ROOT.ui.shelf -> $ROOT.run.state"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ui that names a runs state across lines in code is refused`() {
        // Given
        val game = aGameUnder(aSourceFile("ui.table", "val state: $ROOT.run\n    .state.GameState? = null"))
        val expected = "$BEYOND_THE_PORTS$ROOT.ui.table -> $ROOT.run.state"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ui that names the applications output ports is refused`() {
        // Given
        val game = aGameUnder(aSourceFile("ui.shelf", "import $ROOT.application.port.output.ContentSource")) +
            ("reroll-application/port" to listOf(aSourceFile("application.port.input.play", ""), aSourceFile("application.port.output", "")))
        val expected = "$BEYOND_THE_PORTS$ROOT.ui.shelf -> $ROOT.application.port.output"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ui that names kotlinx serialization beside its routes is refused`() {
        // Given
        val game = mapOf(
            UI to listOf(
                aSourceFile("ui.frame", "import kotlinx.serialization.Serializable"),
                aSourceFile("ui.shelf", "import kotlinx.serialization.json.Json"),
            ),
        )
        val expected = "The UI may name a serialization library only in $ROOT.ui.frame, where its routes are: " +
            "$ROOT.ui.shelf -> kotlinx.serialization"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ui that names the desktops drawing windows or sound is refused`() {
        // Given
        val game = mapOf(
            UI to listOf(
                aSourceFile("ui.look", "import java.awt.Color"),
                aSourceFile("ui.frame", "val button = javax.swing.JButton()"),
                aSourceFile("ui.sound", "val mixers = javax.sound.sampled.AudioSystem.getMixerInfo()"),
            ),
        )
        val expected = "$DESKTOP_JAVA$ROOT.ui.frame -> javax.swing; $ROOT.ui.look -> java.awt; $ROOT.ui.sound -> javax.sound"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ui that names desktop java across lines is refused`() {
        // Given
        val game = mapOf(UI to listOf(aSourceFile("ui.look", "val desktop = java\n    .awt.Desktop.isDesktopSupported()")))
        val expected = "$DESKTOP_JAVA$ROOT.ui.look -> java.awt"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ui that names the desktops files or preferences is refused`() {
        // Given
        val game = mapOf(
            UI to listOf(
                aSourceFile("ui.saves", "import java.io.File"),
                aSourceFile("ui.sound", "import java.util.prefs.Preferences"),
            ),
        )
        val expected = "$DESKTOP_JAVA$ROOT.ui.saves -> java.io.File; $ROOT.ui.sound -> java.util.prefs"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(game) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ui whose comments and text alone name desktop java is not refused`() {
        // Given
        val game = mapOf(
            UI to listOf(aSourceFile("ui.look", "// not java.awt.Color\nval note = \"no javax.swing here\"\nval fileName = \"java.io.File\"")),
        )
        val expected = mapOf(UI to emptySet<String>())

        // When
        val actual = PackageGraph(game).moduleEdges

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a desktop app may name the desktops java`() {
        // Given
        val game = mapOf("reroll-app/desktop" to listOf(aSourceFile("desktop", "import java.awt.Desktop\nimport javax.swing.JFrame")))
        val expected = mapOf("reroll-app/desktop" to emptySet<String>())

        // When
        val actual = PackageGraph(game).moduleEdges

        // Then
        assertEquals(expected, actual)
    }

    // What each platform answers for itself, the actual side of an expect, is the platform's own code.
    @Test
    fun `the uis desktop code may name the desktops sound`() {
        // Given
        val shared = mapOf(UI to listOf(aSourceFile("ui.audio", "expect fun openSpeaker(): Speaker?")))
        val desktop = mapOf(UI to listOf(aSourceFile("ui.audio", "import javax.sound.sampled.AudioSystem")))
        val expected = mapOf(UI to emptySet<String>())

        // When
        val actual = PackageGraph(shared, desktop).moduleEdges

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the uis desktop code may still name nothing of the game beyond the driving ports`() {
        // Given
        val shared = aGameUnder(aSourceFile("ui.audio", ""))
        val desktop = mapOf(UI to listOf(aSourceFile("ui.audio", "import $ROOT.run.state.GameState")))
        val expected = "$BEYOND_THE_PORTS$ROOT.ui.audio -> $ROOT.run.state"

        // When
        val actual = assertFailsWith<IllegalStateException> { PackageGraph(shared, desktop) }.message

        // Then
        assertEquals(expected, actual)
    }
}
