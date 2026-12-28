package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.adventure.TO_END
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.run.manifest
import kotlin.test.Test
import kotlin.test.assertEquals

// Each heading a scene links for its DM, its NPCs' and encounters' among them, is held to the books as the game opens
// them: where its book's record leads it now, the heading its file prints there, and the text the library reads.
class BookLinkCheckTest {
    @Test
    fun `a link the game opens is not told`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0001-prone', 'lore/0001-prone#face-down'] }\n")
            lore("main/library/lore")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.linkIssues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a link no record leads, or to a heading its file does not print, is told by the link as written`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0009-gone', 'lore/0002-hall'] }\n")
            lore("main/library/lore", ids = """["0001-prone", "0002-hall"]""")
        }
        val expected = listOf(
            ofTale("start", "lore/0009-gone", "no book's record of section ids leads it to a heading"),
            ofTale("start", "lore/0002-hall", "its book's file prints no heading of it"),
        )

        // When
        val actual = storage.linkIssues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book that shares its name with a rules plugin shipping no library opens its links`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0001-prone'] }\n")
            manifest("main/rules/lore")
            lore("main/library/lore")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.linkIssues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a link whose heading the library cannot read, as an earlier root's copy of its book is read, is told`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0001-prone'] }\n")
            file("early/library/lore/0002-other.md", "## Other\n")
            lore("main/library/lore")
        }
        val expected = listOf(ofTale("start", "lore/0001-prone", "its book's library cannot read its section"))

        // When
        val actual = storage.checked("early", "main").findings.filterIsInstance<PackFinding.LinkToNoSection>().map { it.issue }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an NPCs and an encounters links are held like the scenes own`() {
        // Given
        val storage = aStorage {
            tale(
                scenes = "- id: start\n  text: S\n  choices:\n" +
                    "    - { label: Fight, effects: [{ kind: startEncounter, encounter: gate }, { kind: adjustAttitude, npc: keeper, by: 1 }, $TO_END] }\n" +
                    "- { id: end, text: E }\n",
            )
            file("$TALE/npcs.yaml", "- { id: keeper, name: K, pronouns: P, motive: M, library: ['lore/0007-keeper'] }\n")
            file("$TALE/encounters.yaml", "- { id: gate, foes: [tale:foe/x], library: ['lore/0008-gate'] }\n")
            lore("main/library/lore")
        }
        val expected = listOf(
            ofTale("start", "lore/0007-keeper", "no book's record of section ids leads it to a heading"),
            ofTale("start", "lore/0008-gate", "no book's record of section ids leads it to a heading"),
        )

        // When
        val actual = storage.linkIssues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading the rule system adds to a scene's links is held like the written ones`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0001-prone'] }\n")
            lore("main/library/lore")
        }
        val expected = listOf(ofTale("start", "lore/0009-gone", "no book's record of section ids leads it to a heading"))

        // When
        val actual = storage.checked(linked = { it.written + "lore/0009-gone" }).findings
            .filterIsInstance<PackFinding.LinkToNoSection>().map { it.issue }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the rule system refuses is told for that, and its links are not held to the books`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0009-gone'] }\n")
            lore("main/library/lore")
        }
        val refusal = Issue("tale", null, "no hero to play")
        val expected = listOf<PackFinding>(PackFinding.Refused(refusal))

        // When
        val actual = storage.checked(bound = { _, _, _ -> listOf(refusal) }).findings
            .filter { it is PackFinding.Refused || it is PackFinding.LinkToNoSection }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a link written twice in a scene is told once`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0009-gone', 'lore/0009-gone'] }\n")
            lore("main/library/lore")
        }
        val expected = listOf(ofTale("start", "lore/0009-gone", "no book's record of section ids leads it to a heading"))

        // When
        val actual = storage.linkIssues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a link an earlier save named is opened where its book's record leads it now`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0000-old', 'lore/0000-old#face-down'] }\n")
            lore("main/library/lore", aliases = """{"0000-old": "0001-prone"}""")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.linkIssues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a link to a heading the library's copy of its file does not print is told`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0001-prone#face-down'] }\n")
            file("early/library/lore/0001-prone.md", "## Prone\n\nOn the ground.\n")
            lore("main/library/lore")
        }
        val expected = listOf(ofTale("start", "lore/0001-prone#face-down", "its book's library cannot read its section"))

        // When
        val actual = storage.checked("early", "main").findings.filterIsInstance<PackFinding.LinkToNoSection>().map { it.issue }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a link to read-aloud boxes the section holds is not told`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0001-prone#face-down#box=1', 'lore/0001-prone#box=1-2'] }\n")
            lore("main/library/lore")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.linkIssues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a box past the sections last read-aloud box, or a malformed box fragment, is told by the link as written`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0001-prone#face-down#box=2', 'lore/0001-prone#box=2-3', 'lore/0001-prone#face-down#box=0'] }\n")
            lore("main/library/lore")
        }
        val expected = listOf(
            ofTale("start", "lore/0001-prone#face-down#box=2", "its section has no read-aloud box numbered 2, only 1"),
            ofTale("start", "lore/0001-prone#box=2-3", "its section has no read-aloud box numbered 3, only 2"),
            ofTale("start", "lore/0001-prone#face-down#box=0", "its box fragment \"box=0\" is not box=N or box=N-M, N from 1 and M no less"),
        )

        // When
        val actual = storage.linkIssues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a link to the notes a section prints beside its read-aloud boxes is not told`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0003-hall#notes', 'lore/0003-hall#stair#notes'] }\n")
            lore("main/library/lore", ids = """["0003-hall", "0003-hall#stair"]""")
            file("main/library/lore/0003-hall.md", "## Hall\n\n> [!read-aloud]\n> Dust.\n\n### Stair\n\nIt creaks.\n")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.linkIssues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a link to the notes of a section that has none, or of no section, is told by the link as written`() {
        // Given
        val storage = aStorage {
            tale(scenes = "- { id: start, text: S, library: ['lore/0001-prone#face-down#notes', 'lore/0009-gone#notes'] }\n")
            lore("main/library/lore")
        }
        val expected = listOf(
            ofTale("start", "lore/0001-prone#face-down#notes", "its section has no notes beside its read-aloud boxes"),
            ofTale("start", "lore/0009-gone#notes", "no book's record of section ids leads it to a heading"),
        )

        // When
        val actual = storage.linkIssues()

        // Then
        assertEquals(expected, actual)
    }

    private fun Storage.linkIssues(): List<Issue> = checked().findings.filterIsInstance<PackFinding.LinkToNoSection>().map { it.issue }

    // A made-up book in [at] whose record holds [ids] and [aliases], its one file printing Prone and, under it, Face Down.
    private fun Storage.lore(at: String, ids: String = """["0001-prone", "0001-prone#face-down"]""", aliases: String = "{}") {
        file("$at/index.json", """{ "title": "Lore", "entries": [{ "path": ["Prone"], "file": "0001-prone.md" }] }""")
        file("$at/0001-prone.md", "## Prone\n\n> [!read-aloud]\n> The lantern gutters.\n\n### Face Down\n\n> [!read-aloud]\n> Dust.\n")
        file("$at/ids.json", """{"ids": $ids, "aliases": $aliases}""")
    }

    private fun ofTale(scene: String, link: String, why: String) = Issue("tale", TALE, "scene $scene links \"$link\": $why")
}
