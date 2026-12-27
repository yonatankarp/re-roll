package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.InstalledTwice
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.RequirementNotMet
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version
import kotlin.test.Test
import kotlin.test.assertEquals

// What the scan hands on is what a run's plugins are chosen from, so a plugin installed twice stops a run that needs
// it once for each later copy, in the order the scan met the copies.
class ScanSelectionTest {
    private fun findingsOf(catalog: Catalog, requested: String): List<Selection.Finding> =
        when (val selection = Selection.of(catalog.installed, PluginId.of(requested), listOf(D6System.definition))) {
            is Selection.Selected -> emptyList()
            is Selection.Refused -> selection.findings
        }

    private fun loadedOf(catalog: Catalog, requested: String): List<String> =
        when (val selection = Selection.of(catalog.installed, PluginId.of(requested), listOf(D6System.definition))) {
            is Selection.Selected -> selection.order.map { it.id.value }
            is Selection.Refused -> error("Refused: ${selection.findings}")
        }

    @Test
    fun `a run is refused for each copy it needs in the order the copies were met`() {
        // Given
        val catalog = mainAndExtra().scan("main", "extra")
        val expected = listOf("a", "heist", "a0").map { InstalledTwice(PluginId.of(it)) }

        // When
        val actual = findingsOf(catalog, "tale")

        // Then
        assertEquals(expected, actual)
    }

    // With the roots the other way round the copies first met are version 2, which tale's requirements refuse.
    @Test
    fun `the first copy met is the one a run reads`() {
        // Given
        val catalog = mainAndExtra().scan("extra", "main")
        val expected = listOf("a", "a0", "heist").map {
            RequirementNotMet(PluginId.of("tale"), PluginId.of(it), CaretRange.of("^1"), Version.of("2.0.0"))
        } + listOf("a", "a0", "heist").map { InstalledTwice(PluginId.of(it)) }

        // When
        val actual = findingsOf(catalog, "tale")

        // Then
        assertEquals(expected, actual)
    }

    // An adventure's own files are read once its plugins are chosen; choosing them finds nothing here.
    @Test
    fun `a run that needs no plugin installed twice is chosen`() {
        // Given
        val catalog = mainAndExtra().scan("main", "extra")
        val expected = mapOf("a.b" to listOf("a.b"), "quest" to listOf("a-b", "quest"))

        // When
        val actual = expected.keys.associateWith { loadedOf(catalog, it) }

        // Then
        assertEquals(expected, actual)
    }
}
