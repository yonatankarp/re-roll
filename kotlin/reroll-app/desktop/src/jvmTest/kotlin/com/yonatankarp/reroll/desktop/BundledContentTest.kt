package com.yonatankarp.reroll.desktop

import java.nio.file.Path
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readBytes
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import kotlin.test.Test
import kotlin.test.assertEquals

// What the installers carry of the repository's content: the shipped D&D adventures and the SRD rules they play, as
// they stand, and nothing else: no test packs, and none of the old game's code under plugins/systems.
class BundledContentTest {
    @Test
    fun `the installers carry the shipped plugins and the notices and nothing else`() {
        // Given
        val expected = listOf("THIRD_PARTY_LIBRARIES.md", "THIRD_PARTY_NOTICES.md", "plugins")

        // When
        val actual = bundled.listDirectoryEntries().map { it.name }.sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the plugins carried are the two shipped adventures and the srd rules`() {
        // Given
        val expected = listOf("adventures/goblin-ambush", "adventures/haunted-house", "rules/srd52")

        // When
        val actual = bundled.resolve(PLUGINS).filesUnder().filter { it.name == MANIFEST }.map { it.parent.invariantSeparatorsPathString }.sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every file of the shipped plugins is carried as it stands`() {
        // Given
        val shipped = listOf("adventures", "rules/srd52").flatMap { folder ->
            repository.resolve(PLUGINS).resolve(folder).let { root -> root.filesUnder().map { Path.of(folder).resolve(it) } }
        }
        val expected = shipped.associate { it.toString() to repository.resolve(PLUGINS).resolve(it).readBytes().toList() }

        // When
        val actual = bundled.resolve(PLUGINS).filesUnder().associate { it.toString() to bundled.resolve(PLUGINS).resolve(it).readBytes().toList() }

        // Then
        assertEquals(expected, actual)
    }

    /** Every file under this folder, by its path from it. */
    private fun Path.filesUnder(): List<Path> = walk().filter { it.isRegularFile() }.map { it.relativeTo(this) }.toList()

    private companion object {
        const val PLUGINS = "plugins"
        const val MANIFEST = "plugin.yaml"
    }
}
