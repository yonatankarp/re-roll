package com.yonatankarp.reroll.yaml.install

import kotlin.test.Test
import kotlin.test.assertEquals

// What a zip would install, or the words a refusal tells the player. Each row is one way a zip is refused.
class PlanInstallTest {
    @Test
    fun `each zip the game cannot install is refused in the words the player reads`() {
        // Given
        val shipped = mapOf("goblin-ambush" to "plugins/adventures/goblin-ambush")
        val rows = listOf(
            Triple(aZip(), emptyMap(), "The zip is empty."),
            Triple(aZip("__MACOSX/tale/plugin.yaml" to TALE, ".DS_Store" to "x", "tale/.hidden.yaml" to "x"), emptyMap(), "The zip is empty."),
            Triple(aZip("tale/readme.md" to "x"), emptyMap(), "The zip has no plugin.yaml, so it isn't a plugin."),
            Triple(
                aZip("a/plugin.yaml" to aManifest("a", "rules"), "b/plugin.yaml" to aManifest("b", "rules")),
                emptyMap(),
                "The zip holds 2 plugins outside the content folders. Zip one plugin, or lay a book out as adventures/, rules/, assets/ and library/.",
            ),
            Triple(aZip("a/b/plugin.yaml" to TALE), emptyMap(), "a/b/plugin.yaml is too deep in the zip. Zip the plugin's own folder."),
            Triple(aZip("tale/plugin.yaml" to TALE, "notes.md" to "x"), emptyMap(), "notes.md is outside the plugin's folder in the zip."),
            Triple(aZip("plugin.yaml" to "a: [b"), emptyMap(), "plugin.yaml isn't valid YAML."),
            Triple(aZip("adventures/readme.md" to "x", "adventures/tale/plugin.yaml" to TALE), emptyMap(), "adventures/readme.md is a stray file, outside any book's folder."),
            Triple(aZip("adventures/Tale/plugin.yaml" to TALE), emptyMap(), "adventures/Tale isn't a folder name the game can install."),
            Triple(aZip("tale/plugin.yaml" to TALE, "tale/../../evil.yaml" to "x"), emptyMap(), "tale/../../evil.yaml isn't a path the game can install."),
            Triple(aZip("plugin.yaml" to TALE, "/etc/evil.yaml" to "x"), emptyMap(), "/etc/evil.yaml isn't a path the game can install."),
            Triple(aZip("plugin.yaml" to TALE, "a\n.yaml" to "x"), emptyMap(), "a\n.yaml isn't a path the game can install."),
            Triple(aZip("tale/plugin.yaml" to TALE, "tale\\..\\..\\evil.yaml" to "x"), emptyMap(), "tale\\..\\..\\evil.yaml isn't a path the game can install."),
            Triple(
                aZip("adventures/tale/plugin.yaml" to TALE, "adventures/tale/../../../evil.yaml" to "x"),
                emptyMap(),
                "adventures/tale/../../../evil.yaml isn't a path the game can install.",
            ),
            Triple(aZip("tale/plugin.yaml" to TALE, "tale/run.sh" to "x"), emptyMap(), "tale/run.sh isn't a file type adventures/ may hold."),
            Triple(aZip("assets/tale/notes.md" to "x"), emptyMap(), "assets/tale/notes.md isn't a file type assets/ may hold."),
            Triple(aZip("library/glossary.txt" to "x"), emptyMap(), "library/glossary.txt is a stray file, outside any book's folder."),
            Triple(aZip("rules/srd/spells.yaml" to "[]"), emptyMap(), "rules/srd has no plugin.yaml, so it isn't a plugin."),
            Triple(aZip("adventures/tale/plugin.yaml" to aManifest("other")), emptyMap(), "adventures/tale/plugin.yaml names adventures/other."),
            Triple(aZip("rules/tale/plugin.yaml" to TALE), emptyMap(), "rules/tale/plugin.yaml names adventures/tale."),
            Triple(aZip("plugin.yaml" to aManifest("goblin-ambush")), shipped, "The game already ships a plugin called goblin-ambush, so this one can't replace it."),
            Triple(aZip("plugin.yaml" to TALE), mapOf("tale" to "books/rules/tale"), "You already have a plugin called tale, at books/rules/tale."),
        )
        val expected = rows.map { it.third }

        // When
        val actual = rows.map { (zip, known) -> planOf(zip, known) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin at the top of its zip goes in the folder its kind names under its id`() {
        // Given
        val zip = aZip("plugin.yaml" to TALE, "scenes.yaml" to "[]")
        val expected = listOf("adventures/tale" to listOf("plugin.yaml" to "plugin.yaml", "scenes.yaml" to "scenes.yaml"))

        // When
        val actual = planOf(zip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin in a folder of its own goes in under its id whatever its folder is called`() {
        // Given
        val zip = aZip("my-tale/plugin.yaml" to TALE, "my-tale/scenes.yaml" to "[]", "my-tale/assets/cover.png" to "p")
        val expected = listOf(
            "adventures/tale" to listOf(
                "my-tale/plugin.yaml" to "plugin.yaml",
                "my-tale/scenes.yaml" to "scenes.yaml",
                "my-tale/assets/cover.png" to "assets/cover.png",
            ),
        )

        // When
        val actual = planOf(zip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book laid out as the content folder goes in part by part with its glossary`() {
        // Given
        val zip = aZip(
            "adventures/tale/plugin.yaml" to TALE,
            "adventures/tale/scenes.yaml" to "[]",
            "assets/tale/cover.png" to "p",
            "library/glossary.json" to "{}",
        )
        val expected = listOf(
            "adventures/tale" to listOf("adventures/tale/plugin.yaml" to "plugin.yaml", "adventures/tale/scenes.yaml" to "scenes.yaml"),
            "assets/tale" to listOf("assets/tale/cover.png" to "cover.png"),
            "library/glossary.json" to listOf("library/glossary.json" to ""),
        )

        // When
        val actual = planOf(zip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book in a folder of its own goes in as though it were not`() {
        // Given
        val zip = aZip("my-book/adventures/tale/plugin.yaml" to TALE, "my-book/assets/tale/cover.png" to "p")
        val expected = listOf(
            "adventures/tale" to listOf("my-book/adventures/tale/plugin.yaml" to "plugin.yaml"),
            "assets/tale" to listOf("my-book/assets/tale/cover.png" to "cover.png"),
        )

        // When
        val actual = planOf(zip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip written with backslashes between folders is read by its names as written`() {
        // Given
        val zip = aZip("tale\\plugin.yaml" to TALE, "tale\\scenes.yaml" to "[]")
        val expected = listOf("adventures/tale" to listOf("tale\\plugin.yaml" to "plugin.yaml", "tale\\scenes.yaml" to "scenes.yaml"))

        // When
        val actual = planOf(zip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin the player already has in the same place is installed over it`() {
        // Given
        val zip = aZip("plugin.yaml" to TALE)
        val expected = listOf("adventures/tale" to listOf("plugin.yaml" to "plugin.yaml"))

        // When
        val actual = planOf(zip, mapOf("tale" to "books/adventures/tale"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin goes in the worlds folder`() {
        // Given
        val zip = aZip("plugin.yaml" to aManifest("realm", "world"))
        val expected = listOf("worlds/realm" to listOf("plugin.yaml" to "plugin.yaml"))

        // When
        val actual = planOf(zip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a manifest that is no manifest is refused with each of its flaws in the order its keys are checked`() {
        // Given
        val zip = aZip("plugin.yaml" to "id: tale\nkind: adventure\n")
        val expected = "plugin.yaml isn't a valid plugin manifest: version: missing, expected text; sdk: missing, expected text; " +
            "distribution: must be one of \"shipped\", \"private\"; system: missing, expected text"

        // When
        val actual = planOf(zip)

        // Then
        assertEquals(expected, actual)
    }
}
