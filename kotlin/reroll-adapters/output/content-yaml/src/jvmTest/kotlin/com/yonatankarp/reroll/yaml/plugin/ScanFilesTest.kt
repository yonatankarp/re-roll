package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

private const val NOT_ALLOWED = "file type is not allowed"
private const val SYMLINK = "symlinks are not allowed"

// A plugin holds data only, in a folder of its own: what else is found in a kind folder is told, file by file in the
// order of their paths, before what is wrong with any plugin's manifest.
class ScanFilesTest {
    private fun aCluttered() = aStorage {
        plugin("plugins/rules/a")
        plugin("plugins/rules/b")
        listOf("notes.md", "script.js", "image.svg", "noextension", ".hidden", ".yaml", "LOUD.YAML")
            .forEach { file("plugins/rules/a/$it") }
        listOf("sub/.DS_Store", ".DS_Store", "sub/.yaml")
            .forEach { file("plugins/rules/a/$it") }
        file("plugins/rules/a/data/x.json")
        file("plugins/rules/a/page.html")
        file("plugins/rules/stray.txt")
        file("plugins/rules/.DS_Store")
        file("plugins/rules/only-ds/.DS_Store")
        file("plugins/rules/nomanifest/notes.md")
        file("plugins/rules/b/logic.wasm")
        emptyFolder("plugins/rules/empty")
        link("plugins/rules/a/link.yaml", "plugin.yaml")
        link("plugins/rules/linked", "a")
        link("plugins/rules/b/.DS_Store", "../a/notes.md")
        link("plugins/rules/only-link/link.md", "../a/notes.md")
        link("plugins/adventures", "rules")
    }

    @Test
    fun `every file a plugin may not hold is told in the order of its path`() {
        // Given
        val storage = aCluttered()
        val expected = listOf(
            issue("a", "plugins/rules/a/.hidden", NOT_ALLOWED),
            issue("a", "plugins/rules/a/.yaml", NOT_ALLOWED),
            issue("a", "plugins/rules/a/image.svg", NOT_ALLOWED),
            issue("a", "plugins/rules/a/link.yaml", SYMLINK),
            issue("a", "plugins/rules/a/noextension", NOT_ALLOWED),
            issue("a", "plugins/rules/a/page.html", NOT_ALLOWED),
            issue("a", "plugins/rules/a/script.js", NOT_ALLOWED),
            issue("a", "plugins/rules/a/sub/.yaml", NOT_ALLOWED),
            issue("b", "plugins/rules/b/.DS_Store", SYMLINK),
            issue("b", "plugins/rules/b/logic.wasm", NOT_ALLOWED),
            issue("linked", "plugins/rules/linked", SYMLINK),
            issue("only-link", "plugins/rules/only-link/link.md", SYMLINK),
            issue("stray.txt", "plugins/rules/stray.txt", "stray file outside a plugin"),
            issue("nomanifest", "plugins/rules/nomanifest/plugin.yaml", "missing plugin.yaml"),
            issue("only-link", "plugins/rules/only-link/plugin.yaml", "missing plugin.yaml"),
            issue("", "plugins/adventures", SYMLINK),
        )

        // When
        val actual = storage.scan("plugins").issues()

        // Then
        assertEquals(expected, actual)
    }

    // A plugin may hold files it may not, and is still read: what may run is told, and never run.
    @Test
    fun `a plugin with files it may not hold is still handed on`() {
        // Given
        val storage = aCluttered()
        val expected = listOf("a 1.0.0", "b 1.0.0")

        // When
        val actual = storage.scan("plugins").installedSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a root with no kind folders holds nothing`() {
        // Given
        val storage = aStorage { emptyFolder("plugins") }
        val expected = emptyList<String>()

        // When
        val catalog = storage.scan("plugins", "nowhere")
        val actual = catalog.installedSeen() + catalog.issues().map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }
}
