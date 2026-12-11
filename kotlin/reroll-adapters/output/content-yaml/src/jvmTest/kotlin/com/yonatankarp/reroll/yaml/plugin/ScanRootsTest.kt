package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.content.Issue
import org.junit.jupiter.api.Assumptions.assumeTrue
import java.nio.file.FileSystems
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

    // Each is a recorded difference (odd-plugin-roots): the scan reads the folder a root leads to, not the root's text.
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

    // A recorded difference (odd-plugin-roots): a file where a folder is looked for holds nothing, and the scan goes on.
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

    // Each refused whatever roots come before it, the path read as written: a root written from the top of the file
    // system, even one inside the storage, and one that leads out of the storage and back in are refused as one that
    // stays outside is (two recorded differences, odd-plugin-roots), and so is the empty root.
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

    // Only the empty root is refused: a root of spaces or a tab is the folder of that name, if there is one.
    @Test
    fun `a root of nothing but spaces or a tab is the folder of that name`() {
        // Given
        // Windows names no folder with only spaces and no file with a tab, so there it has no such root to scan.
        assumeTrue("posix" in FileSystems.getDefault().supportedFileAttributeViews())
        val storage = aStorage { plugin(" /rules/q") }
        val roots = listOf(" ", "\t", "  ")
        val expected = listOf(listOf("q 1.0.0"), emptyList(), emptyList())

        // When
        val actual = roots.map { root -> storage.scan(root).installedSeen() }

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
