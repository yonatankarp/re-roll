package com.yonatankarp.reroll.desktop

import it.krzeminski.snakeyaml.engine.kmp.api.Load
import java.nio.file.Path
import kotlin.io.path.PathWalkOption
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isSymbolicLink
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readBytes
import kotlin.io.path.readText
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import kotlin.test.Test
import kotlin.test.assertEquals

// What the installers carry of the repository's content: the shipped D&D adventures and the SRD rules they play, as
// they stand, and nothing else: no test packs, none of the old game's code under plugins/systems, nothing of the owner's
// books, no plugin its manifest keeps from shipping, and no link that copying them would follow out of their folders.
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
        val shipped = SHIPPED_FOLDERS.flatMap { folder ->
            repository.resolve(PLUGINS).resolve(folder).let { root -> root.filesUnder().map { Path.of(folder).resolve(it) } }
        }
        val expected = shipped.associate { it.toString() to repository.resolve(PLUGINS).resolve(it).readBytes().toList() }

        // When
        val actual = bundled.resolve(PLUGINS).filesUnder().associate { it.toString() to bundled.resolve(PLUGINS).resolve(it).readBytes().toList() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every plugin the installers carry is one its manifest lets ship`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = bundled.resolve(PLUGINS).filesUnder().filter { it.name == MANIFEST }
            .filterNot { manifest -> (Load().loadOne(bundled.resolve(PLUGINS).resolve(manifest).readText()) as? Map<*, *>)?.get(DISTRIBUTION) == SHIPPED }
            .map { it.invariantSeparatorsPathString }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing the installers carry lies in a folder of the owner's books`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = bundled.filesUnder().map { it.invariantSeparatorsPathString }.filter { path -> path.split('/').any { it in BOOKS } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped plugins hold no link for the installers to follow`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = SHIPPED_FOLDERS.flatMap { folder ->
            repository.resolve(PLUGINS).resolve(folder).walk(PathWalkOption.INCLUDE_DIRECTORIES).filter { it.isSymbolicLink() }
                .map { it.relativeTo(repository).invariantSeparatorsPathString }
        }

        // Then
        assertEquals(expected, actual)
    }

    /** Every file under this folder, by its path from it. */
    private fun Path.filesUnder(): List<Path> = walk().filter { it.isRegularFile() }.map { it.relativeTo(this) }.toList()

    private companion object {
        const val PLUGINS = "plugins"
        const val MANIFEST = "plugin.yaml"
        const val DISTRIBUTION = "distribution"
        const val SHIPPED = "shipped"
        val SHIPPED_FOLDERS = listOf("adventures", "rules/srd52")

        // The folders the owner's books are kept in, now and under their old name, which are never redistributed.
        val BOOKS = setOf("books", "private")
    }
}
