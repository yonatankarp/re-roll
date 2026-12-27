package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.run.manifest
import com.yonatankarp.reroll.yaml.run.story
import kotlin.test.Test
import kotlin.test.assertEquals

// Every plugin is read with what it requires, as a run of it would be, and what keeps it from loading is told once.
class PluginsCheckTest {
    private val keep = PluginId.of("keep")
    private val tale = PluginId.of("tale")

    @Test
    fun `every plugin is checked in order of id`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/zed")
            manifest("extra/rules/keep")
            tale(private = true)
        }
        val expected = listOf(keep, tale, PluginId.of("zed"))

        // When
        val actual = storage.checked("main", "extra").checked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what keeps a required plugin from loading is told once after what the scan found`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/keep")
            file("main/rules/keep/foes/a.yaml", "- 3\n")
            manifest(TALE, requires = listOf("keep" to "^1"), licence = "GPL-3.0-or-later")
            story(TALE)
            file("main/rules/stray.yaml")
        }
        val expected = listOf(
            PackFinding.Scanned(Catalog.Finding.StrayFile("stray.yaml", "main/rules/stray.yaml")),
            PackFinding.Refused(Issue("keep", "main/rules/keep/foes/a.yaml", "0: expected a map, found a number")),
        )

        // When
        val actual = storage.checked().findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin that needs a world plugin loads with it and nothing is told`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/keep", requires = listOf("lore" to "^1"))
            world("main/worlds/lore")
        }
        val expected = emptyList<PackFinding>()

        // When
        val actual = storage.checked().findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin that needs a world plugin that requires a rules plugin is refused`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/keep", requires = listOf("lore" to "^1"))
            manifest("main/rules/base")
            world("main/worlds/lore", requires = listOf("base"))
        }
        val expected = listOf(PackFinding.Refused(Issue("lore", null, "a world plugin can require only world plugins, not \"base\"")))

        // When
        val actual = storage.checked().findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin that needs a world plugin is read with it and what is wrong in it told`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/keep", requires = listOf("lore" to "^1"))
            file("main/rules/keep/foes/a.yaml", "- 3\n")
            world("main/worlds/lore")
        }
        val expected = listOf(PackFinding.Refused(Issue("keep", "main/rules/keep/foes/a.yaml", "0: expected a map, found a number")))

        // When
        val actual = storage.checked().findings.filterIsInstance<PackFinding.Broken>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin is checked by the scan and never as a run of its own`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/keep", requires = listOf("lore" to "^1"))
            world("main/worlds/lore")
        }
        val expected = listOf(keep)

        // When
        val actual = storage.checked().checked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the scan finds wrong with a world plugin is told`() {
        // Given
        val storage = aStorage { file("main/worlds/lore/plugin.yaml", "id: lore\nkind: world\nversion: 1.0.0\nsdk: ^1\n") }
        val expected = listOf(
            PackFinding.Scanned(Catalog.Finding.Malformed("lore", "main/worlds/lore/plugin.yaml", Flaw("distribution", Problem.NotOneOf(listOf("shipped", "private"))))),
        )

        // When
        val actual = storage.checked().findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin that needs a plugin there is not is still told as missing it`() {
        // Given
        val storage = aStorage { manifest("main/rules/keep", requires = listOf("lost" to "^1")) }
        val expected = listOf(PackFinding.Refused(Issue("keep", null, "missing plugin \"lost\"")))

        // When
        val actual = storage.checked().findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each piece of content not played yet is told once`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/keep")
            file("main/rules/keep/foes/a.yaml", "- { id: keep:foe/x, menace: 2 }\n")
            manifest(TALE, requires = listOf("keep" to "^1"), licence = "GPL-3.0-or-later")
            story(TALE)
        }
        val expected = listOf(PackFinding.Piece(Content.NotPlayed(keep, "main/rules/keep/foes/a.yaml", "0.menace", "menace")))

        // When
        val actual = storage.checked().findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder of a kind not played yet is left out of the run and told`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/keep")
            file("main/rules/keep/rumours/a.yaml", "- { id: keep:rumour/a }\n")
            file("main/rules/keep/rulings/a.yaml", "- { id: keep:ruling/a, name: A ruling, source: A book, text: It rules. }\n")
        }
        val expected = listOf(
            PackFinding.UnplayedFolder(keep, "main/rules/keep/rulings"),
            PackFinding.UnplayedFolder(keep, "main/rules/keep/rumours"),
        )

        // When
        val actual = storage.checked(unread = mapOf("rumours" to "rumour")).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's library is held to the entities and a heading naming none fails`() {
        // Given
        val storage = aStorage {
            file("main/library/handbook/0001-intro.md", "# Chapter 1: Intro\n## Gloom\n")
            file("main/library/notes/readme.txt")
        }
        val expected = listOf(
            "Library coverage, 1 books, 2 headings: 0 linked, 1 structural, 1 missing",
            "  handbook: 2 headings: 0 linked, 1 structural, 1 missing (unclassified 1)",
            "Missing by kind: unclassified 1",
        )

        // When
        val actual = storage.checked().coverage.lines()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the rule system refuses in an adventure's content is told`() {
        // Given
        val storage = aStorage { tale(private = true) }
        val refusal = Issue("tale", null, "no hero to play")
        val expected = listOf(PackFinding.Refused(refusal))

        // When
        val actual = storage.checked(bound = { _, _, _ -> listOf(refusal) }).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the rule system finds would play wrong is told of each of a plugin's own entries`() {
        // Given
        val storage = aStorage {
            manifest("main/rules/keep")
            file("main/rules/keep/foes/a.yaml", "- { id: keep:foe/x }\n- { id: keep:foe/y }\n")
            manifest(TALE, requires = listOf("keep" to "^1"), licence = "GPL-3.0-or-later")
            story(TALE)
            file("$TALE/foes/a.yaml", "- { id: tale:foe/z }\n")
        }
        val lint = { entry: Yaml -> listOfNotNull((entry as? Yaml.Mapping)?.get("id")?.let { "looked at" }) }
        val expected = listOf(
            PackFinding.Lint(keep, "keep:foe/x", "looked at"),
            PackFinding.Lint(keep, "keep:foe/y", "looked at"),
            PackFinding.Lint(tale, "tale:foe/z", "looked at"),
        )

        // When
        val actual = storage.checked(lint = lint).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin the scan finds a fault in has neither its pictures nor its entries checked`() {
        // Given
        val storage = aStorage {
            tale(private = true)
            file("$TALE/notes.exe")
            file("$TALE/assets/index.json", """[{ "file": "gone.webp" }]""")
        }
        val lint = { _: Yaml -> listOf("looked at") }
        val expected = listOf(PackFinding.Scanned(Catalog.Finding.FileTypeNotAllowed("tale", "$TALE/notes.exe")))

        // When
        val actual = storage.checked(lint = lint).findings

        // Then
        assertEquals(expected, actual)
    }
}
