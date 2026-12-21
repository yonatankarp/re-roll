package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

// Plugins are met root by root as the roots are given, in each root rules before adventures, and in each of those
// folder by folder in the order of their files' paths. Every manifest met is handed on, a later copy of an id too.
class ScanOrderTest {
    @Test
    fun `every plugin is handed on in the order it is met`() {
        // Given
        val storage = mainAndExtra()
        val expected = listOf(
            "a-b 1.0.0", "a.b 1.0.0", "a 1.0.0", "a0 1.0.0", "heist 1.0.0", "quest 1.0.0",
            "a 2.0.0", "heist 2.0.0", "a0 2.0.0", "tale 1.0.0",
        )

        // When
        val actual = storage.scan("main", "extra").installedSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roots are scanned in the order given`() {
        // Given
        val storage = mainAndExtra()
        val expected = listOf(
            "a 2.0.0", "heist 2.0.0", "a0 2.0.0", "tale 1.0.0",
            "a-b 1.0.0", "a.b 1.0.0", "a 1.0.0", "a0 1.0.0", "heist 1.0.0", "quest 1.0.0",
        )

        // When
        val actual = storage.scan("extra", "main").installedSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each later copy of a plugin is found where it is met`() {
        // Given
        val storage = mainAndExtra()
        val expected = listOf(
            issue("a", "extra/rules/a/plugin.yaml", "duplicate plugin id, also at main/rules/a"),
            issue("heist", "extra/rules/heist/plugin.yaml", "duplicate plugin id, also at main/adventures/heist"),
            issue("a0", "extra/adventures/a0/plugin.yaml", "duplicate plugin id, also at main/rules/a0"),
        )

        // When
        val actual = storage.scan("main", "extra").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventures are those whose first copy is in an adventures folder`() {
        // Given
        val storage = mainAndExtra()
        val expected = mapOf(
            listOf("main", "extra") to listOf("heist", "quest", "tale"),
            listOf("extra", "main") to listOf("a0", "tale", "quest"),
        )

        // When
        val actual = expected.keys.associateWith { roots ->
            storage.scan(*roots.toTypedArray()).adventures.map { it.value }
        }

        // Then
        assertEquals(expected, actual)
    }
}
