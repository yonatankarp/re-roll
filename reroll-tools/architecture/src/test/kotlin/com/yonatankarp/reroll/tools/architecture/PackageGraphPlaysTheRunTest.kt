package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// Only the use cases opt into playing a session's run on; a driver that opts in itself, or turns the compiler's opt-in
// errors off, is refused, whatever the compiler would let it call.
class PackageGraphPlaysTheRunTest {
    private companion object {
        const val OPTS_IN = "Only the use cases opt into playing a session's run on (PlaysTheRun), and no main code turns off an opt-in error: "
    }

    private fun optingIn(name: String) = aSourceFile(name, "@OptIn(PlaysTheRun::class)\nfun play() = Unit")

    @Test
    fun `a driver that opts in itself is refused`() {
        // Given
        val bot = mapOf("reroll-adapters/input/bot" to listOf(optingIn("bot")))
        val expected = listOf("$OPTS_IN$ROOT.bot -> PlaysTheRun")

        // When
        val actual = PackageGraph(bot).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped game's composition root that opts in is refused`() {
        // Given
        val desktop = mapOf("reroll-app/desktop" to listOf(optingIn("desktop")))
        val expected = listOf("$OPTS_IN$ROOT.desktop -> PlaysTheRun")

        // When
        val actual = PackageGraph(desktop).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ports the use cases the harness and the test fixtures may name it`() {
        // Given
        val allowed = mapOf(
            "reroll-application/port" to listOf(optingIn("application.port.input.play")),
            "reroll-application/usecase" to listOf(optingIn("application.usecase")),
            "reroll-app/headless" to listOf(optingIn("headless.replay")),
            "reroll-fixtures/test-kit" to listOf(optingIn("fixtures.play")),
        )
        val expected = emptyList<String>()

        // When
        val actual = PackageGraph(allowed).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the harness outside its determinism check and a fixture outside the test kit are refused`() {
        // Given
        val elsewhere = mapOf(
            "reroll-app/headless" to listOf(optingIn("headless")),
            "reroll-fixtures/other" to listOf(optingIn("fixtures.other")),
        )
        val expected = listOf("$OPTS_IN$ROOT.fixtures.other -> PlaysTheRun; $ROOT.headless -> PlaysTheRun")

        // When
        val actual = PackageGraph(elsewhere).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a driver that suppresses an opt-in error in any form is refused`() {
        // Given
        val bot = mapOf(
            "reroll-adapters/input/bot" to listOf(
                "@file:Suppress(\"OPT_IN_USAGE_ERROR\")\n\npackage $ROOT.bot\n\nfun play() = Unit\n",
                aSourceFile("bot.turn", "@Suppress(\"UNCHECKED_CAST\", \"OPT_IN_USAGE\")\nfun turn() = Unit"),
                aSourceFile("bot.walk", "@Suppress(names = [\"OPT_IN_USAGE_ERROR\"])\nfun walk() = Unit"),
            ),
        )
        val expected = listOf(
            "$OPTS_IN$ROOT.bot -> OPT_IN_USAGE_ERROR; $ROOT.bot.turn -> OPT_IN_USAGE; $ROOT.bot.walk -> OPT_IN_USAGE_ERROR",
        )

        // When
        val actual = PackageGraph(bot).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a suppress whose names are hidden in a concatenation a constant a template or escapes is refused`() {
        // Given
        val bot = mapOf(
            "reroll-adapters/input/bot" to listOf(
                aSourceFile("bot.joined", "@Suppress(\"OPT_\" + \"IN_USAGE_ERROR\")\nfun joined() = Unit"),
                aSourceFile("bot.named", "@Suppress(HIDDEN)\nfun named() = Unit"),
                aSourceFile("bot.templated", "@Suppress(\"${'$'}{HIDDEN}\")\nfun templated() = Unit"),
                aSourceFile("bot.escaped", "@Suppress(\"\\u004FPT_IN_USAGE_ERROR\")\nfun escaped() = Unit"),
            ),
        )
        val expected = listOf(
            OPTS_IN + listOf(
                "$ROOT.bot.escaped -> OPT_IN_USAGE_ERROR",
                "$ROOT.bot.joined -> Suppress(\"OPT_\" + \"IN_USAGE_ERROR\")",
                "$ROOT.bot.named -> Suppress(HIDDEN)",
                "$ROOT.bot.templated -> Suppress(\"${'$'}{HIDDEN}\")",
            ).joinToString("; "),
        )

        // When
        val actual = PackageGraph(bot).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `suppress renamed by an import alias or a typealias is refused`() {
        // Given
        val bot = mapOf(
            "reroll-adapters/input/bot" to listOf(
                "@file:Q(\"OPT_\" + \"IN_USAGE_ERROR\")\n\npackage $ROOT.bot\n\nimport kotlin.Suppress as Q\n\nfun play() = Unit\n",
                aSourceFile("bot.quiet", "typealias Quiet = Suppress\n\n@Quiet(\"OPT_\" + \"IN_USAGE_ERROR\")\nfun quiet() = Unit"),
            ),
        )
        val expected = listOf("$OPTS_IN$ROOT.bot -> import kotlin.Suppress as Q; $ROOT.bot.quiet -> typealias Quiet = Suppress")

        // When
        val actual = PackageGraph(bot).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a suppress of an opt-in error is refused in the use cases too`() {
        // Given
        val usecase = mapOf("reroll-application/usecase" to listOf(aSourceFile("application.usecase", "@Suppress(\"OPT_IN_USAGE_ERROR\")\nfun play() = Unit")))
        val expected = listOf("$OPTS_IN$ROOT.application.usecase -> OPT_IN_USAGE_ERROR")

        // When
        val actual = PackageGraph(usecase).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a driver that only says the name in a comment or a text is not refused`() {
        // Given
        val bot = mapOf("reroll-adapters/input/bot" to listOf(aSourceFile("bot", "// PlaysTheRun\nval said = \"PlaysTheRun\"")))
        val expected = emptyList<String>()

        // When
        val actual = PackageGraph(bot).violations

        // Then
        assertEquals(expected, actual)
    }
}
