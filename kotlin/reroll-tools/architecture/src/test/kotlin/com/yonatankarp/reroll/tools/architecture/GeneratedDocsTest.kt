package com.yonatankarp.reroll.tools.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class GeneratedDocsTest {
    @Test
    fun `the committed diagrams and package graph are what the code generates`() {
        // Given
        val root = File(System.getProperty("architecture.root"))
        val modules = System.getProperty("architecture.modules").split(",")
        val committed = root.resolve(CLASSES).walk().filter { it.isFile }
            .map { it.relativeTo(root).invariantSeparatorsPath } + ARCHITECTURE
        val expected = emptyList<String>()
        val regenerate = "These differ from the code; run `$REGENERATE` in kotlin/ and commit"

        // When
        val generated = generate(root, modules, architectureSettings)
        val actual = (generated.keys + committed).distinct().sorted()
            .filter { path -> generated[path] != root.resolve(path).takeIf { it.isFile }?.readText() }

        // Then
        assertEquals(expected, actual, regenerate)
    }
}
