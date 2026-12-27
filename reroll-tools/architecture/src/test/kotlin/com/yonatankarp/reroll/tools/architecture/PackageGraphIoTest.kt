package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// The domain, the application and the rule systems do no I/O; the adapters do it for them.
class PackageGraphIoTest {
    @Test
    fun `a domain module application module or rule system that names java io is refused`() {
        // Given
        val game = mapOf(
            "reroll-domain/run" to listOf(aSourceFile("run.log", "import java.io.File")),
            "reroll-application/usecase" to listOf(aSourceFile("application.usecase", "val home = java.nio.file.Path.of(\"\")")),
            "reroll-plugins/tavern" to listOf(aSourceFile("tavern", "import java.net.URI\nimport javax.net.ssl.SSLContext")),
        )
        val expected = listOf(
            "The domain, the application and a rule system name no Java I/O: " +
                "$ROOT.application.usecase -> java.nio; $ROOT.run.log -> java.io; $ROOT.tavern -> java.net; $ROOT.tavern -> javax.net",
        )

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter may name java io`() {
        // Given
        val game = mapOf("reroll-adapters/output/cellar" to listOf(aSourceFile("cellar", "import java.nio.file.Files")))
        val expected = emptyList<String>()

        // When
        val actual = PackageGraph(game).violations

        // Then
        assertEquals(expected, actual)
    }
}
