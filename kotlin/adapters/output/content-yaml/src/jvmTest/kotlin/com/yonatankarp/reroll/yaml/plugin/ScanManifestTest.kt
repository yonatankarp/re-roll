package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

private const val NOTHING_READ = "Invalid input: expected object, received undefined"

// Each plugin's manifest is read, and must be one YAML document, a manifest, of its folder's name and its kind
// folder's kind. A manifest is read through a symlink only to a file inside the storage.
class ScanManifestTest {
    // What is told of the manifest of [plugin], a rules plugin unless said.
    private fun toldOf(plugin: String, message: String, folder: String = "rules") =
        issue(plugin, "plugins/$folder/$plugin/plugin.yaml", message)

    private fun manifests() = aStorage {
        plugin("plugins/rules/good")
        plugin("plugins/rules/wrong-id")
        plugin("plugins/rules/an-adventure", kind = "adventure")
        plugin("plugins/adventures/a-rules")
        val manifest = "kind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\ndistribution: shipped\n"
        val world = "kind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: shipped\n"
        file("plugins/rules/wrong-id/plugin.yaml", "id: other\n$manifest")
        file("plugins/rules/unclosed/plugin.yaml", "id: [unclosed")
        file("plugins/rules/two-documents/plugin.yaml", "id: two-documents\n---\nid: again\n")
        file("plugins/rules/key-twice/plugin.yaml", "id: key-twice\nid: key-twice\n")
        file("plugins/rules/malformed/plugin.yaml", "id: malformed\n${manifest.replace("1.0.0", "1.0")}extra: 1\n")
        file("plugins/rules/a-world/plugin.yaml", "id: a-world\n$world")
        file("plugins/rules/world-system/plugin.yaml", "id: world-system\n${world}system: d6@^1\n")
        file("plugins/rules/world-id/plugin.yaml", "id: elsewhere\n$world")
        file("plugins/rules/empty-file/plugin.yaml", "")
        file("plugins/rules/a-folder/plugin.yaml/notes.md")
        file("plugins/rules/linked-in/notes.md")
        file("plugins/rules/linked-out/notes.md")
        link("plugins/rules/linked-in/plugin.yaml", "../good/plugin.yaml")
        link("plugins/rules/linked-out/plugin.yaml", outside.toString())
    }

    @Test
    fun `every manifest that cannot be a plugin of its folder is told why`() {
        // Given
        val storage = manifests()
        val expected = listOf(
            toldOf("linked-in", "symlinks are not allowed"),
            toldOf("linked-out", "symlinks are not allowed"),
            toldOf("a-folder", "cannot read"),
            toldOf("a-folder", NOTHING_READ),
            toldOf("a-world", "kind \"world\" does not belong in rules/"),
            toldOf("an-adventure", "kind \"adventure\" does not belong in rules/"),
            toldOf("empty-file", "Invalid input: expected object, received null"),
            toldOf("key-twice", "cannot read"),
            toldOf("key-twice", NOTHING_READ),
            toldOf("linked-in", "manifest id \"good\" must match its folder name"),
            toldOf("linked-out", "cannot read"),
            toldOf("linked-out", NOTHING_READ),
            toldOf("malformed", "version: Invalid input: expected string, received number"),
            toldOf("malformed", "Unrecognized key: \"extra\""),
            toldOf("two-documents", "cannot read"),
            toldOf("two-documents", NOTHING_READ),
            toldOf("unclosed", "cannot read"),
            toldOf("unclosed", NOTHING_READ),
            toldOf("world-id", "manifest id \"elsewhere\" must match its folder name"),
            toldOf("world-system", "Unrecognized key: \"system\""),
            toldOf("wrong-id", "manifest id \"other\" must match its folder name"),
            toldOf("a-rules", folder = "adventures", message = "kind \"rules\" does not belong in adventures/"),
        )

        // When
        val actual = storage.scan("plugins").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only a manifest of its folder is handed on`() {
        // Given
        val storage = manifests()
        val expected = listOf("good 1.0.0")

        // When
        val actual = storage.scan("plugins").installedSeen()

        // Then
        assertEquals(expected, actual)
    }

    // A symlink that leads out of the storage is never followed: the reason names the manifest's own path.
    @Test
    fun `a manifest that leads out of the storage is not read`() {
        // Given
        val storage = manifests()
        val escaped = "path escapes storage root: plugins/rules/linked-out/plugin.yaml"
        val expected = toldOf("linked-out", "cannot read: $escaped")

        // When
        val actual = storage.scan("plugins").findings.filter { it.plugin == "linked-out" }[1].issue

        // Then
        assertEquals(expected, actual)
    }
}
