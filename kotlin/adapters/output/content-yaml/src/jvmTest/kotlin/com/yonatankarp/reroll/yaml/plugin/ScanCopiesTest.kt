package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

private const val NOT_A_DISTRIBUTION = "Invalid option: expected one of \"shipped\"|\"private\""

// A plugin counts as installed only once its manifest is read as a plugin of its folder; only then is a later
// one of its id a copy. Copies are found across roots and across the kind folders of one root.
class ScanCopiesTest {
    // x first in main as an adventure among rules, then in extra and more; y as rules and as an adventure in main,
    // then in extra; z first with a broken manifest in extra, then in more.
    private fun threeRoots() = aStorage {
        plugin("main/rules/x", kind = "adventure")
        plugin("extra/rules/x", version = "2.0.0")
        plugin("more/rules/x", version = "3.0.0")
        plugin("main/rules/y")
        plugin("main/adventures/y", kind = "adventure", version = "2.0.0")
        plugin("extra/rules/y", version = "3.0.0")
        file("extra/rules/z/plugin.yaml", "id: z\nkind: rules\nversion: x\n")
        plugin("more/rules/z")
    }

    @Test
    fun `a copy is only of a plugin that was read`() {
        // Given
        val storage = threeRoots()
        val expected = listOf(
            issue("x", "main/rules/x/plugin.yaml", "kind \"adventure\" does not belong in rules/"),
            issue("y", "main/adventures/y/plugin.yaml", "duplicate plugin id, also at main/rules/y"),
            issue("y", "extra/rules/y/plugin.yaml", "duplicate plugin id, also at main/rules/y"),
            issue("z", "extra/rules/z/plugin.yaml", "version: must be x.y.z"),
            issue("z", "extra/rules/z/plugin.yaml", "sdk: Invalid input: expected string, received undefined"),
            issue("z", "extra/rules/z/plugin.yaml", "distribution: $NOT_A_DISTRIBUTION"),
            issue("z", "extra/rules/z/plugin.yaml", "system: Invalid input: expected string, received undefined"),
            issue("x", "more/rules/x/plugin.yaml", "duplicate plugin id, also at extra/rules/x"),
        )

        // When
        val actual = storage.scan("main", "extra", "more").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every copy that was read is handed on`() {
        // Given
        val storage = threeRoots()
        val expected = listOf("y 1.0.0", "y 2.0.0", "x 2.0.0", "y 3.0.0", "x 3.0.0", "z 1.0.0")

        // When
        val actual = storage.scan("main", "extra", "more").installedSeen()

        // Then
        assertEquals(expected, actual)
    }
}
