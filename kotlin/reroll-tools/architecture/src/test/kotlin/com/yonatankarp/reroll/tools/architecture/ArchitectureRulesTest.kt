package com.yonatankarp.reroll.tools.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The game's own main code and build files, held to the architecture rules; GeneratedDocsTest checks only the docs.
class ArchitectureRulesTest {
    private val edges = File(System.getProperty("architecture.edges"))

    @Test
    fun `the main code and the build files break no architecture rule`() {
        // Given
        val root = File(System.getProperty("architecture.root"))
        val modules = System.getProperty("architecture.modules").split(",")
        val sources = File(System.getProperty("architecture.sources"))
        val expected = emptyList<String>()

        // When
        val actual = violations(root, modules, edges, sources)

        // Then
        assertEquals(expected, actual, "An architecture violation: kotlin/CLAUDE.md's rules say which way each must point")
    }

    @Test
    fun `the dependencies read from gradle hold edges the build files declare`() {
        // Given
        val expected = mapOf(
            "reroll-app/desktop" to setOf("reroll-application/usecase"),
            "reroll-fixtures/system-d6" to setOf("reroll-domain/kernel"),
            "reroll-adapters/input/ui-compose" to setOf("reroll-application/port", "third-party/concentus"),
        )

        // When
        val actual = moduleLists(edges.readText())
            .filterKeys { it in expected.keys }
            .mapValues { (module, to) -> to.intersect(expected.getValue(module)) }

        // Then
        assertEquals(expected, actual, "The dependencies read from Gradle's model miss edges every build file declares")
    }

    // The shared code of a multiplatform module, what its build generates, and a Java module's sources: a reader that
    // read none of them would find no folder outside its module, and the rules test would pass on nothing.
    @Test
    fun `the source directories read from gradle hold folders the build files compile`() {
        // Given
        val sources = File(System.getProperty("architecture.sources"))
        val expected = mapOf(
            "reroll-adapters/input/ui-compose" to setOf(
                "reroll-adapters/input/ui-compose/src/commonMain/kotlin",
                "reroll-adapters/input/ui-compose/build/generated/compose/resourceGenerator/kotlin/commonResClass",
            ),
            "third-party/concentus" to setOf("third-party/concentus/src/main/java"),
        )

        // When
        val actual = moduleLists(sources.readText())
            .filterKeys { it in expected.keys }
            .mapValues { (module, directories) -> directories.intersect(expected.getValue(module)) }

        // Then
        assertEquals(expected, actual, "The source directories read from Gradle's model miss folders every build file compiles")
    }
}
