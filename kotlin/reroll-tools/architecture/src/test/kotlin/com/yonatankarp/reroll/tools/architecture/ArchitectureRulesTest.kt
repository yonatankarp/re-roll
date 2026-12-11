package com.yonatankarp.reroll.tools.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The game's own main code and build files, held to the architecture rules; GeneratedDocsTest checks only the docs.
class ArchitectureRulesTest {
    @Test
    fun `the main code and the build files break no architecture rule`() {
        // Given
        val root = File(System.getProperty("architecture.root"))
        val modules = System.getProperty("architecture.modules").split(",")
        val edges = File(System.getProperty("architecture.edges"))
        val expected = emptyList<String>()

        // When
        val actual = violations(root, modules, edges)

        // Then
        assertEquals(expected, actual, "An architecture violation: kotlin/CLAUDE.md's rules say which way each must point")
    }
}
