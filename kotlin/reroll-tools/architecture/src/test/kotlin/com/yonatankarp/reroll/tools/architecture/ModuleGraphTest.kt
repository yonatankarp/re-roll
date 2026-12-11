package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// Which modules each build file hands its main code, and which of those edges are refused.
class ModuleGraphTest {
    /** A multiplatform build file whose main code depends on [main] and whose tests depend on [tests]. */
    private fun aBuildFile(main: List<String> = emptyList(), tests: List<String> = emptyList()) = """
        |plugins {
        |    alias(libs.plugins.kotlin.multiplatform)
        |}
        |
        |kotlin {
        |    jvm()
        |    sourceSets {
        |        commonMain.dependencies {
        |${main.joinToString("\n") { "            api(project(\":${it.replace('/', ':')}\"))" }}
        |        }
        |        jvmTest.dependencies {
        |            implementation(kotlin("test"))
        |${tests.joinToString("\n") { "            implementation(project(\":${it.replace('/', ':')}\"))" }}
        |        }
        |    }
        |}
        |""".trimMargin()

    @Test
    fun `a main source sets dependency is an edge and a tests is not`() {
        // Given
        val build = mapOf(
            "reroll-domain/story" to aBuildFile(main = listOf("reroll-domain/kernel"), tests = listOf("reroll-fixtures/system-d6")),
        )
        val expected = mapOf("reroll-domain/story" to setOf("reroll-domain/kernel"))

        // When
        val actual = ModuleGraph(build).edges

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a test configuration and a commented out dependency are no edge`() {
        // Given
        val build = mapOf(
            "reroll-app/desktop" to """
                |// The window, at https://example.org/re-roll.
                |dependencies {
                |    implementation(project(":reroll-adapters:input:ui-compose")) // the screens
                |    // implementation(project(":reroll-fixtures:system-d6"))
                |    /* implementation(project(":reroll-app:headless")) */
                |    testImplementation(project(":reroll-fixtures:system-d6"))
                |}
                |""".trimMargin(),
        )
        val expected = mapOf("reroll-app/desktop" to setOf("reroll-adapters/input/ui-compose"))

        // When
        val actual = ModuleGraph(build).edges

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter may depend on a rule system the ports another adapter and third party code`() {
        // Given
        val build = mapOf(
            "reroll-adapters/output/dnd-files" to aBuildFile(
                main = listOf("reroll-plugins/dnd", "reroll-application/port", "reroll-adapters/output/save", "third-party/concentus"),
            ),
        )
        val expected = emptyList<String>()

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the harness may depend on the use cases the json save format and a test rule system`() {
        // Given
        val build = mapOf(
            "reroll-app/headless" to aBuildFile(
                main = listOf("reroll-application/usecase", "reroll-adapters/output/save-json", "reroll-fixtures/system-d6"),
            ),
        )
        val expected = emptyList<String>()

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }

    // An edge the reader cannot see could break any rule, so a build file that hides one fails the check.
    @Test
    fun `a build file naming a project in a form not read is refused`() {
        // Given
        val build = mapOf(
            "reroll-adapters/input/bot" to "dependencies {\n    add(\"implementation\", project(\":reroll-application:usecase\"))\n}\n",
        )
        val expected = listOf(
            "A build file names a project in a form this check cannot read; write configuration(project(\":path\")): " +
                "reroll-adapters/input/bot: add(\"implementation\", project(\":reroll-application:usecase\"))",
        )

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a module that depends on a layer further out is refused`() {
        // Given
        val build = mapOf("reroll-domain/run" to aBuildFile(main = listOf("reroll-application/port")))
        val expected = listOf("A module depends on a layer further out than its own: reroll-domain/run -> reroll-application/port")

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a module that depends on a layer further out only in its tests is not refused`() {
        // Given
        val build = mapOf("reroll-domain/run" to aBuildFile(tests = listOf("reroll-fixtures/system-d6")))
        val expected = emptyList<String>()

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system that depends on a domain module but the kernel is refused`() {
        // Given
        val build = mapOf("reroll-plugins/dnd" to aBuildFile(main = listOf("reroll-domain/kernel", "reroll-domain/story")))
        val expected = listOf("A rule system may depend only on the kernel: reroll-plugins/dnd -> reroll-domain/story")

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }

    // The bot draws its own answers on the kernel's dice.
    @Test
    fun `a driving adapter may depend on the ports the kernel and third party code`() {
        // Given
        val build = mapOf(
            "reroll-adapters/input/bot" to aBuildFile(
                main = listOf("reroll-application/port", "reroll-domain/kernel", "third-party/concentus"),
            ),
        )
        val expected = emptyList<String>()

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a driving adapter that depends on a driven adapter is refused`() {
        // Given
        val build = mapOf(
            "reroll-adapters/input/bot" to aBuildFile(
                main = listOf("reroll-application/port", "reroll-adapters/output/content-yaml"),
            ),
        )
        val expected = listOf(
            "A driving adapter may depend only on the application's ports, the kernel and third-party code: " +
                "reroll-adapters/input/bot -> reroll-adapters/output/content-yaml",
        )

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter that depends on the use cases is refused`() {
        // Given
        val build = mapOf("reroll-adapters/output/save" to aBuildFile(main = listOf("reroll-application/usecase")))
        val expected = listOf(
            "Only a composition root (a module under reroll-app/) may depend on the application's use cases: " +
                "reroll-adapters/output/save -> reroll-application/usecase",
        )

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a test rule system that depends on the json save format is refused`() {
        // Given
        val build = mapOf("reroll-fixtures/system-d6-files" to aBuildFile(main = listOf("reroll-adapters/output/save-json")))
        val expected = listOf(
            "Only a composition root (a module under reroll-app/) may depend on the JSON save format: " +
                "reroll-fixtures/system-d6-files -> reroll-adapters/output/save-json",
        )

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shipped composition root that depends on a test rule system or the harness is refused`() {
        // Given
        val build = mapOf(
            "reroll-app/desktop" to aBuildFile(main = listOf("reroll-fixtures/system-d6", "reroll-app/headless")),
        )
        val expected = listOf(
            "Only the harness (reroll-app/headless) and a test rule system may depend on either: " +
                "reroll-app/desktop -> reroll-app/headless; reroll-app/desktop -> reroll-fixtures/system-d6",
        )

        // When
        val actual = ModuleGraph(build).violations

        // Then
        assertEquals(expected, actual)
    }
}
