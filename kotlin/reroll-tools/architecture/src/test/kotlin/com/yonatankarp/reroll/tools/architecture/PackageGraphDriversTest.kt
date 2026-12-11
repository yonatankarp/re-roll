package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// What the bot and the black box may name, the driving ports and what they name, and which way the ports point.
class PackageGraphDriversTest {
    private companion object {
        const val BOT = "reroll-adapters/input/bot"
        const val BLACK_BOX = "reroll-adapters/input/blackbox"
        const val BEYOND_THE_PORTS = "A driving adapter may name only its own packages, the application's driving ports and what they name, " +
            "and the bot the kernel's dice: "
        const val INTO_DRIVEN_PORTS = "The driving ports may not name the driven ports, which name theirs: "
    }

    /** The game below the drivers: a driving port that names a run's turn, a run's state, and the kernel's dice. */
    private fun aGameUnder(driver: String, vararg sources: String) = mapOf(
        "reroll-application/port" to listOf(
            aSourceFile("application.port.input.play", "import $ROOT.run.turn.Step"),
            aSourceFile("application.port.output", ""),
        ),
        "reroll-domain/run" to listOf(aSourceFile("run.turn", ""), aSourceFile("run.state", "")),
        "reroll-domain/kernel" to listOf(aSourceFile("kernel.dice", "")),
        driver to sources.toList(),
    )

    @Test
    fun `the bot may name a driving port what the port names and the kernels dice`() {
        // Given
        val game = aGameUnder(
            BOT,
            aSourceFile(
                "bot",
                "import $ROOT.application.port.input.play.Session\nimport $ROOT.run.turn.Step\nimport $ROOT.kernel.dice.SeededDice",
            ),
        )
        val expected = emptyList<String>()

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bot that names a runs state no port names is refused`() {
        // Given
        val game = aGameUnder(BOT, aSourceFile("bot", "import $ROOT.run.state.GameState"))
        val expected = listOf("$BEYOND_THE_PORTS$ROOT.bot -> $ROOT.run.state")

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    // The dice are the bot's own, to draw its answers; the black box plays the answers its case gives.
    @Test
    fun `the black box that names the kernels dice no port names is refused`() {
        // Given
        val game = aGameUnder(BLACK_BOX, aSourceFile("blackbox", "import $ROOT.kernel.dice.SeededDice"))
        val expected = listOf("$BEYOND_THE_PORTS$ROOT.blackbox -> $ROOT.kernel.dice")

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the black box that names the driven ports is refused`() {
        // Given
        val game = aGameUnder(BLACK_BOX, aSourceFile("blackbox", "import $ROOT.application.port.output.SaveStore"))
        val expected = listOf("$BEYOND_THE_PORTS$ROOT.blackbox -> $ROOT.application.port.output")

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a driven port may name a driving ports types`() {
        // Given
        val ports = mapOf(
            "reroll-application/port" to listOf(
                aSourceFile("application.port.input.save", ""),
                aSourceFile("application.port.output", "import $ROOT.application.port.input.save.SaveName"),
            ),
        )
        val expected = emptyList<String>()

        // When
        val actual = PackageGraph(ports).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a driving port that names a driven port is refused`() {
        // Given
        val ports = mapOf(
            "reroll-application/port" to listOf(
                aSourceFile("application.port.input.save", "import $ROOT.application.port.output.SaveStore"),
                aSourceFile("application.port.output", ""),
            ),
        )
        val expected = listOf("$INTO_DRIVEN_PORTS$ROOT.application.port.input.save -> $ROOT.application.port.output")

        // When
        val actual = PackageGraph(ports).violations

        // Then
        assertEquals(expected, actual)
    }
}
