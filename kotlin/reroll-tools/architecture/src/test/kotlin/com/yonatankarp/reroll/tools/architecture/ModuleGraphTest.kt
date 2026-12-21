package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// Which of the modules' project dependencies of main code, as Gradle holds them, are refused.
class ModuleGraphTest {
    @Test
    fun `the edges the gradle model wrote are read with a module that depends on none`() {
        // Given
        val written = "reroll-domain/kernel=\nreroll-domain/story=reroll-domain/kernel\nreroll-app/desktop=reroll-app/installed,third-party/concentus\n"
        val expected = mapOf(
            "reroll-domain/kernel" to emptySet(),
            "reroll-domain/story" to setOf("reroll-domain/kernel"),
            "reroll-app/desktop" to setOf("reroll-app/installed", "third-party/concentus"),
        )

        // When
        val actual = moduleLists(written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter may depend on a rule system the ports another adapter and third party code`() {
        // Given
        val edges = mapOf(
            "reroll-adapters/output/dnd-files" to setOf(
                "reroll-plugins/dnd", "reroll-application/port", "reroll-adapters/output/save", "third-party/concentus",
            ),
        )
        val expected = emptyList<String>()

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a module that depends on a layer further out is refused`() {
        // Given
        val edges = mapOf("reroll-domain/run" to setOf("reroll-application/port"))
        val expected = listOf("A module depends on a layer further out than its own: reroll-domain/run -> reroll-application/port")

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system may depend on the kernel`() {
        // Given
        val edges = mapOf("reroll-plugins/dnd" to setOf("reroll-domain/kernel"))
        val expected = emptyList<String>()

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system that depends on a domain module but the kernel is refused`() {
        // Given
        val edges = mapOf("reroll-plugins/dnd" to setOf("reroll-domain/kernel", "reroll-domain/story"))
        val expected = listOf("A rule system may depend only on the kernel: reroll-plugins/dnd -> reroll-domain/story")

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    // The bot draws its own answers on the kernel's dice.
    @Test
    fun `a driving adapter may depend on the ports the kernel and third party code`() {
        // Given
        val edges = mapOf(
            "reroll-adapters/input/bot" to setOf("reroll-application/port", "reroll-domain/kernel", "third-party/concentus"),
        )
        val expected = emptyList<String>()

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a driving adapter that depends on a driven adapter is refused`() {
        // Given
        val edges = mapOf(
            "reroll-adapters/input/bot" to setOf("reroll-application/port", "reroll-adapters/output/content-yaml"),
        )
        val expected = listOf(
            "A driving adapter may depend only on the application's ports, the kernel and third-party code: " +
                "reroll-adapters/input/bot -> reroll-adapters/output/content-yaml",
        )

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the harness may depend on the use cases the json save format and a test rule system`() {
        // Given
        val edges = mapOf(
            "reroll-app/headless" to setOf(
                "reroll-application/usecase", "reroll-adapters/output/save-json", "reroll-fixtures/system-d6",
            ),
        )
        val expected = emptyList<String>()

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter that depends on the use cases is refused`() {
        // Given
        val edges = mapOf("reroll-adapters/output/save" to setOf("reroll-application/usecase"))
        val expected = listOf(
            "Only a composition root (a module under reroll-app/) may depend on the application's use cases: " +
                "reroll-adapters/output/save -> reroll-application/usecase",
        )

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a test rule system that depends on the json save format is refused`() {
        // Given
        val edges = mapOf("reroll-fixtures/system-d6-files" to setOf("reroll-adapters/output/save-json"))
        val expected = listOf(
            "Only a composition root (a module under reroll-app/) may depend on the JSON save format: " +
                "reroll-fixtures/system-d6-files -> reroll-adapters/output/save-json",
        )

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a test rule system may depend on another`() {
        // Given
        val edges = mapOf("reroll-fixtures/system-d6-files" to setOf("reroll-fixtures/system-d6"))
        val expected = emptyList<String>()

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shipped composition root that depends on a test rule system or the harness is refused`() {
        // Given
        val edges = mapOf("reroll-app/desktop" to setOf("reroll-fixtures/system-d6", "reroll-app/headless"))
        val expected = listOf(
            "Only the harness (reroll-app/headless) and a test rule system may depend on either: " +
                "reroll-app/desktop -> reroll-app/headless; reroll-app/desktop -> reroll-fixtures/system-d6",
        )

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    // The importer reads the kernel, D&D's rules and files and the vendored code, and its D&D part the generic one.
    @Test
    fun `a tool may depend on the domain a rule system an adapter third party code and another tool`() {
        // Given
        val edges = mapOf(
            "reroll-tools/importer-dnd" to setOf(
                "reroll-tools/importer", "reroll-domain/kernel", "reroll-plugins/dnd", "reroll-adapters/output/dnd-files",
                "third-party/concentus",
            ),
        )
        val expected = emptyList<String>()

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adapter and a shipped composition root that depend on a tool are refused`() {
        // Given
        val edges = mapOf(
            "reroll-adapters/output/content-yaml" to setOf("reroll-tools/importer"),
            "reroll-app/desktop" to setOf("reroll-tools/importer-dnd"),
        )
        val expected = listOf(
            "A module depends on a layer further out than its own: " +
                "reroll-adapters/output/content-yaml -> reroll-tools/importer; reroll-app/desktop -> reroll-tools/importer-dnd",
        )

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }

    // The importer's approve runs the installed game's check of the plugins.
    @Test
    fun `a tool may depend on the installed game and on no other composition root`() {
        // Given
        val edges = mapOf("reroll-tools/importer-dnd" to setOf("reroll-app/installed", "reroll-app/desktop", "reroll-app/headless"))
        val expected = listOf(
            "Of the composition roots, a tool may depend only on reroll-app/installed: " +
                "reroll-tools/importer-dnd -> reroll-app/desktop; reroll-tools/importer-dnd -> reroll-app/headless",
            "Only the harness (reroll-app/headless) and a test rule system may depend on either: " +
                "reroll-tools/importer-dnd -> reroll-app/headless",
        )

        // When
        val actual = ModuleGraph(edges).violations

        // Then
        assertEquals(expected, actual)
    }
}
