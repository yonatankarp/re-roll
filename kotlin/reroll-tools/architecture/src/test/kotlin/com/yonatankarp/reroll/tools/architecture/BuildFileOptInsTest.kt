package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// A build file's opt-in covers its module's main code, so only the use cases' build file may take PlaysTheRun.
class BuildFileOptInsTest {
    private companion object {
        const val OPT_IN = "compilerOptions { optIn.add(\"com.yonatankarp.reroll.application.port.input.play.PlaysTheRun\") }"
    }

    @Test
    fun `the use cases build file may opt in`() {
        // Given
        val buildFiles = mapOf("reroll-application/usecase" to OPT_IN, "reroll-adapters/input/bot" to "kotlin { jvm() }")
        val expected = emptyList<String>()

        // When
        val actual = buildFileOptIns(buildFiles)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any other build file that opts in is refused, tests and all`() {
        // Given
        val buildFiles = mapOf(
            "reroll-adapters/input/ui-compose" to OPT_IN,
            "reroll-adapters/input/bot" to "sourceSets.commonTest { languageSettings.optIn(\"PlaysTheRun\") }",
        )
        val expected = listOf(
            "Only reroll-application/usecase's build file may opt into PlaysTheRun: " +
                "reroll-adapters/input/bot -> PlaysTheRun; reroll-adapters/input/ui-compose -> PlaysTheRun",
        )

        // When
        val actual = buildFileOptIns(buildFiles)

        // Then
        assertEquals(expected, actual)
    }
}
