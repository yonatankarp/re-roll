package com.yonatankarp.reroll.kernel.plugin

import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version
import kotlin.test.Test
import kotlin.test.assertEquals

class PluginManifestTest {
    // `requires` is kept as written, a plugin named twice and the plugin itself included (section 5 of the plan);
    // the manifest keeps its own list of them.
    @Test
    fun `keeps its requirements as written when the callers list changes`() {
        // Given
        val base = PluginManifest.Requirement(PluginId.of("base"), CaretRange.of("^1"))
        val again = PluginManifest.Requirement(PluginId.of("base"), CaretRange.of("^2"))
        val itself = PluginManifest.Requirement(PluginId.of("pack"), CaretRange.of("^1"))
        val requires = mutableListOf(itself, base, again)
        val manifest = PluginManifest(
            PluginId.of("pack"),
            Version.of("1.0.0"),
            CaretRange.of("^1"),
            SystemRequirement(PluginId.of("rules"), CaretRange.of("^1")),
            requires,
            distribution = Distribution.Shipped,
        )
        val expected = listOf(itself, base, again)

        // When
        requires.clear()
        requires += base
        val actual = manifest.requires

        // Then
        assertEquals(expected, actual)
    }
}
