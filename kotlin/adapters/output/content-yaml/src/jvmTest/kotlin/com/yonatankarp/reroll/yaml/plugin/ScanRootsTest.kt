package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.content.Issue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A root is the folder its path leads to, however it is written, and every root given is scanned.
class ScanRootsTest {
    private fun aRootWithOnePlugin() = aStorage {
        plugin("y/rules/a")
        emptyFolder("z")
    }

    @Test
    fun `a root given twice holds each of its plugins twice`() {
        // Given
        val storage = aRootWithOnePlugin()
        val expected = listOf(issue("a", "y/rules/a/plugin.yaml", "duplicate plugin id, also at y/rules/a")) to
            listOf("a 1.0.0", "a 1.0.0")

        // When
        val catalog = storage.scan("y", "y")
        val actual = catalog.issues() to catalog.installedSeen()

        // Then
        assertEquals(expected, actual)
    }

    // Each is a difference: the old engine cuts each path it lists by the length of the root as written, and so
    // finds no plugin in any of these, and tells of a file under a name cut from the middle of its path.
    @Test
    fun `a root is the folder its path leads to however it is written`() {
        // Given
        val storage = aRootWithOnePlugin()
        val roots = listOf("y/", "y//", "./y", "z/../y")
        val expected = roots.map { emptyList<Issue>() to listOf("y/rules/a") }

        // When
        val actual = roots.map { root ->
            val catalog = storage.scan(root)
            catalog.issues() to catalog.installed.map { requireNotNull(catalog.plugin(it.id)).root }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same root written two ways holds each of its plugins twice`() {
        // Given
        val storage = aRootWithOnePlugin()
        val expected = listOf(issue("a", "y/rules/a/plugin.yaml", "duplicate plugin id, also at y/rules/a"))

        // When
        val actual = storage.scan("y", "./y").issues()

        // Then
        assertEquals(expected, actual)
    }

    // A difference: the old engine stops the scan where a root, or a kind folder, is a file.
    @Test
    fun `a root or a kind folder that is no folder holds no plugin`() {
        // Given
        val storage = aStorage {
            plugin("y/rules/a")
            file("file")
            file("x/rules")
            file("x/adventures")
        }
        val roots = listOf("file", "x", "missing")
        val expected = roots.map { emptyList<Issue>() to emptyList<String>() }

        // When
        val actual = roots.map { root ->
            val catalog = storage.scan(root)
            catalog.issues() to catalog.installedSeen()
        }

        // Then
        assertEquals(expected, actual)
    }

    // Each refused whatever roots come before it. Two are differences: a root written from the top of the file system
    // inside the storage, which the old engine scans and, cutting each path by the root's length, finds no plugin in;
    // and one that leads out of the storage and back in, which the old engine scans. The empty root is the old
    // engine's own refusal.
    @Test
    fun `a root outside the storage or empty is refused whatever roots come before it`() {
        // Given
        val storage = aRootWithOnePlugin()
        val inside = "${storage.folder}/y"
        val outAndBack = "../${storage.folder.fileName}/y"
        val roots = listOf("../x", "y/../../x", "/tmp", inside, outAndBack, "")
        val expected = roots.map { "path escapes storage root: $it/rules" }

        // When
        val actual = roots.map { root -> assertFailsWith<IllegalArgumentException> { storage.scan("y", root) }.message }

        // Then
        assertEquals(expected, actual)
    }

    // The root is listed through the symlink, but no file it leads to is read.
    @Test
    fun `a root that leads out of the storage holds no plugin that can be read`() {
        // Given
        val away = aStorage { plugin("adventures/tale", kind = "adventure") }
        val storage = aStorage { link("main", away.folder.toString()) }
        val file = "main/adventures/tale/plugin.yaml"
        val expected = listOf(
            issue("tale", file, "cannot read: path escapes storage root: $file"),
            issue("tale", file, "Invalid input: expected object, received undefined"),
        )

        // When
        val actual = storage.scan("main").findings.map { it.issue }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a root whose name begins with two dots is a folder of the storage`() {
        // Given
        val storage = aStorage { plugin("..p/rules/a") }
        val expected = emptyList<Issue>() to listOf("a 1.0.0")

        // When
        val catalog = storage.scan("..p")
        val actual = catalog.issues() to catalog.installedSeen()

        // Then
        assertEquals(expected, actual)
    }
}
