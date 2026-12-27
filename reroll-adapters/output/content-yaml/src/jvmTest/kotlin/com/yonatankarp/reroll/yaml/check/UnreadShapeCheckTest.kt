package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.content.UnreadKind
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.run.manifest
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values
import kotlin.test.Test
import kotlin.test.assertEquals

// The entries of a kind no rule reads yet are held to their kind's shape, their ids to their plugin and folder, and
// each id to one declaration in its plugin; a world plugin's entries to a world entry's shape.
class UnreadShapeCheckTest {
    @Test
    fun `a rumour its shape refuses is told at its place in its file`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/rumours/a.yaml", "- { id: keep:rumour/dragon, name: Dragon }\n- { id: keep:rumour/ghost }\n")
        }
        val expected = listOf(Issue("keep", "$KEEP/rumours/a.yaml", "1.name: missing, expected text"))

        // When
        val actual = storage.misshapen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file of rumours that is no list is told`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/rumours/a.yaml", "id: keep:rumour/dragon\nname: Dragon\n")
        }
        val expected = listOf(Issue("keep", "$KEEP/rumours/a.yaml", "must be a list"))

        // When
        val actual = storage.misshapen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty file of rumours declares nothing and is not told`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/rumours/a.yaml", "")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.misshapen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file of rumours that is no yaml is told unreadable`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/rumours/a.yaml", "- [unclosed\n")
        }
        val expected = listOf("$KEEP/rumours/a.yaml")

        // When
        val actual = storage.misshapen().filter { it.message.startsWith("cannot read: ") }.map { it.file }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rumour whose id is of another plugin or another kind is told`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/rumours/a.yaml", "- { id: tower:rumour/dragon, name: Dragon }\n- { id: keep:secret/ghost, name: Ghost }\n")
        }
        val expected = listOf(
            Issue("keep", "$KEEP/rumours/a.yaml", "id \"tower:rumour/dragon\" must start with \"keep:rumour/\""),
            Issue("keep", "$KEEP/rumours/a.yaml", "id \"keep:secret/ghost\" must start with \"keep:rumour/\""),
        )

        // When
        val actual = storage.misshapen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rumour declared twice in its plugin is told the second time`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/rumours/a.yaml", "- { id: keep:rumour/dragon, name: Dragon }\n")
            file("$KEEP/rumours/b.yaml", "- { id: keep:rumour/dragon, name: Wyrm }\n")
        }
        val expected = listOf(Issue("keep", "$KEEP/rumours/b.yaml", "duplicate id \"keep:rumour/dragon\""))

        // When
        val actual = storage.misshapen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rumour that plays as another takes what it leaves out from it`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            manifest(TOWER)
            file("$KEEP/rumours/a.yaml", "- { id: keep:rumour/dragon, name: Dragon }\n")
            file("$TOWER/rumours/a.yaml", "- { id: tower:rumour/dragon, playsAs: keep:rumour/dragon }\n")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.misshapen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rumour that plays as none is told`() {
        // Given
        val storage = aStorage {
            manifest(TOWER)
            file("$TOWER/rumours/a.yaml", "- { id: tower:rumour/dragon, playsAs: keep:rumour/dragon }\n")
        }
        val expected = listOf(Issue("tower", "$TOWER/rumours/a.yaml", "tower:rumour/dragon: plays as unknown entry \"keep:rumour/dragon\""))

        // When
        val actual = storage.misshapen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rumour that plays as an entry of another kind is told`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            manifest(TOWER)
            file("$KEEP/rumours/a.yaml", "- { id: keep:legend/dragon, name: Dragon }\n")
            file("$TOWER/rumours/a.yaml", "- { id: tower:rumour/dragon, playsAs: keep:legend/dragon }\n")
        }
        val expected = Issue("tower", "$TOWER/rumours/a.yaml", "tower:rumour/dragon: plays as unknown entry \"keep:legend/dragon\"")

        // When
        val actual = storage.misshapen().last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin's area says nothing of what it rules on`() {
        // Given
        val storage = aStorage {
            file("main/worlds/lore/plugin.yaml", "id: lore\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n")
            file("main/worlds/lore/areas/a.yaml", "- { id: lore:area/gate, name: Gate, source: Lore, text: A gate., place: lore:place/keep, about: [lore:place/keep] }\n")
        }
        val expected = listOf(Issue("lore", "main/worlds/lore/areas/a.yaml", "0: unknown key \"about\""))

        // When
        val actual = storage.misshapen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin's area that names no place is told`() {
        // Given
        val storage = aStorage {
            file("main/worlds/lore/plugin.yaml", "id: lore\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n")
            file(
                "main/worlds/lore/areas/a.yaml",
                "- { id: lore:area/gate, name: Gate, source: Lore, text: A gate., place: lore:place/keep }\n" +
                    "- { id: lore:area/hall, name: Hall, source: Lore, text: A hall. }\n",
            )
        }
        val expected = listOf(Issue("lore", "main/worlds/lore/areas/a.yaml", "1.place: missing, expected text"))

        // When
        val actual = storage.misshapen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ruling in a rules plugin may name what it rules on and nothing else`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file(
                "$KEEP/rulings/a.yaml",
                "- { id: keep:ruling/a, name: A, source: Keep, text: Yes., about: [keep:rumour/dragon] }\n" +
                    "- { id: keep:ruling/b, name: B, source: Keep, text: No., members: [keep:rumour/dragon] }\n",
            )
        }
        val expected = listOf(Issue("keep", "$KEEP/rulings/a.yaml", "1: unknown key \"members\""))

        // When
        val actual = storage.misshapen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a ruling rules on is a soft link no plugin has to hold`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/rulings/a.yaml", "- { id: keep:ruling/hush, name: Hush?, source: Keep, text: Yes., about: [elsewhere:spell/hush] }\n")
        }
        val expected = emptyList<PackFinding>()

        // When
        val actual = storage.checkedWith(mapOf("rumours" to RUMOURS)).findings.filterIsInstance<PackFinding.Broken>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder of a kind not played yet that the system's files do not leave out refuses the run, as the game's, and is counted`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/rumours/a.yaml", "- { id: keep:rumour/dragon, name: Dragon }\n")
        }
        val expected = listOf(Issue("keep", "$KEEP/rumours/a.yaml", "unknown content folder \"rumours\" for system d6"))

        // When
        val actual = storage.checkedWith(mapOf("rumours" to RUMOURS), leftOut = emptySet())
            .findings.filterIsInstance<PackFinding.Broken>().map { it.issue }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder of a kind not played yet that the system's files leave out is told not played yet and refuses nothing`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/rumours/a.yaml", "- { id: keep:rumour/dragon, name: Dragon }\n")
        }
        val expected = listOf<PackFinding>(PackFinding.UnplayedFolder(PluginId.of("keep"), "$KEEP/rumours"))

        // When
        val actual = storage.checkedWith(mapOf("rumours" to RUMOURS)).findings

        // Then
        assertEquals(expected, actual)
    }

    // The issues told of entries held to their shape, with rumours a kind no rule reads, each needing a name.
    private fun Storage.misshapen(): List<Issue> = checkedWith(mapOf("rumours" to RUMOURS))
        .findings.filterIsInstance<PackFinding.Misshapen>().map { it.issue }

    private companion object {
        const val KEEP = "main/rules/keep"
        const val TOWER = "main/rules/tower"

        val RUMOURS = UnreadKind("rumour") { item ->
            Keys.entry(item) {
                val id = required("id", Values.contentId)
                optional("playsAs", Values.contentId)
                val name = required("name", Values.text)
                if (id != null && name != null) Unit else null
            }
        }
    }
}
