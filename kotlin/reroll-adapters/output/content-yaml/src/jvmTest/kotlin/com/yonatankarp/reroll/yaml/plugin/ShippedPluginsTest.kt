package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.content.Issue
import java.nio.file.Path
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.walk
import kotlin.test.Test
import kotlin.test.assertEquals

private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

private val SRD = listOf("srd52", "1.0.0", "^1", "dnd5.5e@^1")
private val SHIPPED_GOBLINS = listOf("goblin-ambush", "1.0.0", "^1", "dnd5.5e@^1", "srd52 ^1")
private val SHIPPED_HOUSE = listOf("haunted-house", "1.0.0", "^1", "dnd5.5e@^1", "srd52 ^1")
private val D6_BASE = listOf("d6-base", "1.0.0", "^1", "d6@^1")
private val D6_OVERRIDE = listOf("d6-override", "1.0.0", "^1", "d6@^1", "d6-base ^1")
private val D6_GOBLINS = listOf("goblin-ambush", "1.0.0", "^1", "d6@^1", "d6-override ^1")
private val D6_HOUSE = listOf("haunted-house", "1.0.0", "^1", "d6@^1", "d6-base ^1")

// The plugins the game ships with and the packs the tests play, read where they are. Each manifest prints as it is
// written: no version or range of theirs has zeros before a number or a number past the largest whole number.
class ShippedPluginsTest {
    private class Scanned(val manifests: List<List<String>>, val adventures: List<String>, val issues: List<Issue>)

    private fun scanned(vararg roots: String): Scanned {
        val catalog = scanPlugins(Folders(repository), roots.toList())
        val manifests = catalog.installed.map { manifest ->
            val system = manifest.system.let { "${it?.system}@${it?.range}" }
            listOf(manifest.id.value, "${manifest.version}", "${manifest.sdk}", system) +
                manifest.requires.map { "${it.plugin} ${it.range}" }
        }
        return Scanned(manifests, catalog.adventures.map { it.value }, catalog.issues())
    }

    @Test
    fun `the shipped plugins scan clean`() {
        // Given
        val expectedManifests = listOf(SRD, SHIPPED_GOBLINS, SHIPPED_HOUSE)
        val expectedAdventures = listOf("goblin-ambush", "haunted-house")
        val expectedIssues = emptyList<Issue>()

        // When
        val actual = scanned("plugins")

        // Then
        assertEquals(expectedManifests, actual.manifests)
        assertEquals(expectedAdventures, actual.adventures)
        assertEquals(expectedIssues, actual.issues)
    }

    // Each names its licence in its attribution: the SRD's for the rules, the game's own for the adventures.
    @Test
    fun `each shipped plugin names its licence in its attribution`() {
        // Given
        val adventures = "This adventure is part of Re-roll, licensed under the GNU General Public License, version 3 or " +
            "later (GPL-3.0-or-later). Its art and sounds keep their own licences."
        val expected = mapOf(
            "srd52" to "This work includes material from the System Reference Document 5.2 (\"SRD 5.2\") by Wizards of the " +
                "Coast LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2 is licensed under the Creative Commons " +
                "Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode.",
            "goblin-ambush" to adventures,
            "haunted-house" to adventures,
        )

        // When
        val actual = scanPlugins(Folders(repository), listOf("plugins")).plugins.associate { it.manifest.id.value to it.attribution }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the test packs scan clean`() {
        // Given
        val expectedManifests = listOf(D6_BASE, D6_OVERRIDE, D6_GOBLINS, D6_HOUSE)
        val expectedAdventures = listOf("goblin-ambush", "haunted-house")
        val expectedIssues = emptyList<Issue>()

        // When
        val actual = scanned("kotlin/testing/d6")

        // Then
        assertEquals(expectedManifests, actual.manifests)
        assertEquals(expectedAdventures, actual.adventures)
        assertEquals(expectedIssues, actual.issues)
    }

    // Both hold adventures named goblin-ambush and haunted-house, so the second root's are copies.
    @Test
    fun `the shipped plugins and the test packs together hold two adventures twice`() {
        // Given
        val expectedManifests = listOf(SRD, SHIPPED_GOBLINS, SHIPPED_HOUSE, D6_BASE, D6_OVERRIDE, D6_GOBLINS, D6_HOUSE)
        val expectedAdventures = listOf("goblin-ambush", "haunted-house")
        val expectedIssues = listOf("goblin-ambush", "haunted-house").map {
            val copy = "kotlin/testing/d6/adventures/$it/plugin.yaml"
            issue(it, copy, "duplicate plugin id, also at plugins/adventures/$it")
        }

        // When
        val actual = scanned("plugins", "kotlin/testing/d6")

        // Then
        assertEquals(expectedManifests, actual.manifests)
        assertEquals(expectedAdventures, actual.adventures)
        assertEquals(expectedIssues, actual.issues)
    }

    // Every file of content and story, not only the manifests, reads within the reader's bounds.
    @Test
    fun `every YAML file of the shipped plugins and the test packs can be read`() {
        // Given
        val folders = listOf("plugins/rules", "plugins/adventures", "kotlin/testing/d6/rules", "kotlin/testing/d6/adventures")
        val expected = 94 to emptyList<String>()

        // When
        val files = folders.flatMap { folder ->
            repository.resolve(folder).walk().filter { it.name.endsWith(".yaml") }.toList()
        }
        val unreadable = files.filter { file ->
            when (YamlDocument.of(file.readText())) {
                is YamlDocument.Read -> false
                is YamlDocument.Unreadable -> true
            }
        }
        val actual = files.size to unreadable.map { repository.relativize(it).toString() }

        // Then
        assertEquals(expected, actual)
    }
}
