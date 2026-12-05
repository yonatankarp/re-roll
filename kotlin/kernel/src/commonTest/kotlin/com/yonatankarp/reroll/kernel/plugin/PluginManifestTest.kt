package com.yonatankarp.reroll.kernel.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import com.yonatankarp.reroll.kernel.CaretRange
import com.yonatankarp.reroll.kernel.PluginId
import com.yonatankarp.reroll.kernel.Version

class PluginManifestTest {
    // Rule: a value cannot be changed once built, so a caller's list is copied, not kept.
    @Test
    fun keepsItsRequirementsWhenTheCallersListChanges() {
        val requires = mutableListOf(
            PluginRequirement(PluginId.of("srd52"), CaretRange.of("^1")),
            PluginRequirement(PluginId.of("phb"), CaretRange.of("^2")),
        )
        val manifest = PluginManifest(
            id = PluginId.of("lore"),
            version = Version(1, 0, 0),
            sdk = CaretRange.of("^1"),
            kind = PluginKind.World,
            distribution = Distribution.Shipped,
            requires = requires,
            edition = null,
            attribution = null,
        )
        requires.reverse()
        requires += PluginRequirement(PluginId.of("homebrew"), CaretRange.of("^1"))
        assertEquals(listOf("srd52", "phb"), manifest.requires.map { it.plugin.value })
    }
}
