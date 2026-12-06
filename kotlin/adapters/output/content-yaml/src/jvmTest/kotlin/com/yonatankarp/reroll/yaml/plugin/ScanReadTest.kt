package com.yonatankarp.reroll.yaml.plugin

import kotlin.io.path.setPosixFilePermissions
import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals

private const val NOTHING_READ = "Invalid input: expected object, received undefined"

// A manifest is read whatever is written in it: one that would run the reader out of memory or out of stack, or
// cannot be opened, is told so, and every other plugin is read all the same.
class ScanReadTest {
    private val manifest = "kind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\ndistribution: shipped\n"

    // Each level an alias of the one before it [times] times over, [levels] deep. Read whole, 3 over 16 levels and
    // 2 over 25 stand for millions of values.
    private fun aliasesOf(times: Int, levels: Int) = "a0: &a0 [x, x]\n" + (1..levels).joinToString("") { level ->
        "a$level: &a$level [${List(times) { "*a${level - 1}" }.joinToString(", ")}]\n"
    }

    private fun repeated(value: String, times: Int) = List(times) { value }.joinToString(", ")

    private fun nested(depth: Int) = "edition: ${"[".repeat(depth)}${"]".repeat(depth)}\n"

    // flat holds 600 lists side by side, fifty one list fifty times, long 10,001 values: each is read. deep499's
    // edition is a list nested 499 deep in the manifest's map, and deep500's one deeper, past the most this reader
    // takes.
    @Test
    fun `a manifest too large or too deep to read is told it cannot be read and the others are read`() {
        // Given
        val storage = aStorage {
            plugin("y/rules/a")
            plugin("y/rules/z")
            file("y/rules/tagged/plugin.yaml", "id: !!float abc\n$manifest")
            file("y/rules/bomb/plugin.yaml", "id: bomb\n$manifest${aliasesOf(3, 16)}")
            file("y/rules/wide/plugin.yaml", "id: wide\n$manifest${aliasesOf(2, 25)}")
            file("y/rules/deep/plugin.yaml", "id: deep\n$manifest${nested(5000)}")
            file("y/rules/deep499/plugin.yaml", "id: deep499\n$manifest${nested(499)}")
            file("y/rules/deep500/plugin.yaml", "id: deep500\n$manifest${nested(500)}")
            file("y/rules/flat/plugin.yaml", "id: flat\n${manifest}edition: [${repeated("[]", 600)}]\n")
            file("y/rules/fifty/plugin.yaml", "id: fifty\n${manifest}a: &a [x, x]\nb: [${repeated("*a", 50)}]\n")
            file("y/rules/long/plugin.yaml", "id: long\n${manifest}edition: [${repeated("x", 10_001)}]\n")
        }
        val expected = listOf(
            issue("bomb", "y/rules/bomb/plugin.yaml", "cannot read"),
            issue("bomb", "y/rules/bomb/plugin.yaml", NOTHING_READ),
            issue("deep", "y/rules/deep/plugin.yaml", "cannot read"),
            issue("deep", "y/rules/deep/plugin.yaml", NOTHING_READ),
            issue("deep499", "y/rules/deep499/plugin.yaml", "edition: Invalid input: expected string, received array"),
            issue("deep500", "y/rules/deep500/plugin.yaml", "cannot read"),
            issue("deep500", "y/rules/deep500/plugin.yaml", NOTHING_READ),
            issue("fifty", "y/rules/fifty/plugin.yaml", "Unrecognized keys: \"a\", \"b\""),
            issue("flat", "y/rules/flat/plugin.yaml", "edition: Invalid input: expected string, received array"),
            issue("long", "y/rules/long/plugin.yaml", "edition: Invalid input: expected string, received array"),
            issue("tagged", "y/rules/tagged/plugin.yaml", "manifest id \"abc\" must match its folder name"),
            issue("wide", "y/rules/wide/plugin.yaml", "cannot read"),
            issue("wide", "y/rules/wide/plugin.yaml", NOTHING_READ),
        ) to listOf("a 1.0.0", "z 1.0.0")

        // When
        val catalog = storage.scan("y")
        val actual = catalog.issues() to catalog.installedSeen()

        // Then
        assertEquals(expected, actual)
    }

    // Each alias of a value is that value met again. The old reader bounds aliases otherwise (a difference), so the
    // limit is this reader's own: ten thousand values met again are read, one more is not.
    @Test
    fun `aliases may repeat ten thousand values and no more`() {
        // Given
        val storage = aStorage {
            file("y/rules/most/plugin.yaml", "id: most\n${manifest}edition: [&x x, ${repeated("*x", 10_000)}]\n")
            file("y/rules/past/plugin.yaml", "id: past\n${manifest}edition: [&x x, ${repeated("*x", 10_001)}]\n")
        }
        val expected = listOf(
            issue("most", "y/rules/most/plugin.yaml", "edition: Invalid input: expected string, received array"),
            issue("past", "y/rules/past/plugin.yaml", "cannot read"),
            issue("past", "y/rules/past/plugin.yaml", NOTHING_READ),
        )

        // When
        val actual = storage.scan("y").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a manifest symlink that leads nowhere is no manifest and one that leads to itself cannot be read`() {
        // Given
        val storage = aStorage {
            plugin("y/rules/a")
            file("y/rules/dangling/x.md")
            file("y/rules/loop/x.md")
            link("y/rules/dangling/plugin.yaml", "gone.yaml")
            link("y/rules/loop/plugin.yaml", "plugin.yaml")
        }
        val expected = listOf(
            issue("dangling", "y/rules/dangling/plugin.yaml", "symlinks are not allowed"),
            issue("loop", "y/rules/loop/plugin.yaml", "symlinks are not allowed"),
            issue("dangling", "y/rules/dangling/plugin.yaml", "missing plugin.yaml"),
            issue("loop", "y/rules/loop/plugin.yaml", "cannot read"),
            issue("loop", "y/rules/loop/plugin.yaml", NOTHING_READ),
        )

        // When
        val actual = storage.scan("y").issues()

        // Then
        assertEquals(expected, actual)
    }

    // The reason is the storage's path, never where the storage is on this machine.
    @Test
    fun `a manifest that cannot be opened is told so by its path in the storage`() {
        // Given
        val storage = aStorage { plugin("y/rules/locked") }
        val locked = storage.folder.resolve("y/rules/locked/plugin.yaml")
        // Only a file system with POSIX permissions can lock a file, and none is locked to the superuser.
        val posix = "posix" in locked.fileSystem.supportedFileAttributeViews()
        assumeTrue(posix && System.getProperty("user.name") != "root")
        locked.setPosixFilePermissions(emptySet())
        val expected = listOf(
            "cannot read: cannot be opened: y/rules/locked/plugin.yaml",
            NOTHING_READ,
        )

        // When
        val actual = storage.scan("y").findings.map { it.issue.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a manifest is read as UTF-8 after a byte order mark`() {
        // Given
        val storage = aStorage { file("y/rules/bom/plugin.yaml", "﻿id: bom\n${manifest}Ünknown: é\n") }
        val expected = listOf(issue("bom", "y/rules/bom/plugin.yaml", "Unrecognized key: \"Ünknown\""))

        // When
        val actual = storage.scan("y").issues()

        // Then
        assertEquals(expected, actual)
    }

    // Capitals come before small letters, code unit by code unit.
    @Test
    fun `names are listed by their code units`() {
        // Given
        val storage = aStorage {
            plugin("y/rules/cases")
            file("y/rules/cases/Z.js")
            file("y/rules/cases/a.js")
            file("y/rules/Upper/x.md")
            file("y/rules/lower/x.md")
        }
        val expected = listOf(
            issue("cases", "y/rules/cases/Z.js", "file type is not allowed"),
            issue("cases", "y/rules/cases/a.js", "file type is not allowed"),
            issue("Upper", "y/rules/Upper/plugin.yaml", "missing plugin.yaml"),
            issue("lower", "y/rules/lower/plugin.yaml", "missing plugin.yaml"),
        )

        // When
        val actual = storage.scan("y").issues()

        // Then
        assertEquals(expected, actual)
    }
}
