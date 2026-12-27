package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// A world plugin's entries name their place, pantheon and faction among the entries of that world and of the worlds it
// requires, however far down.
class WorldLinkCheckTest {
    @Test
    fun `a place no world of the run declares is told at the entry's file`() {
        // Given
        val storage = aStorage {
            aWorld("realm")
            file("main/worlds/realm/places/a.yaml", "- { id: realm:place/keep, name: Keep, source: Realm, text: A keep., place: realm:place/nowhere }\n")
        }
        val expected = listOf(Issue("realm", "main/worlds/realm/places/a.yaml", "unknown reference \"realm:place/nowhere\""))

        // When
        val actual = storage.unknownReferences()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ruling's place is not held to the world`() {
        // Given
        val storage = aStorage {
            aWorld("realm")
            file("main/worlds/realm/rulings/a.yaml", "- { id: realm:ruling/keep, name: Keep, source: Realm, text: A ruling., place: realm:place/nowhere }\n")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.unknownReferences()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pantheon of a world required through another is held`() {
        // Given
        val storage = aStorage {
            aWorld("gods")
            file("main/worlds/gods/pantheons/a.yaml", "- { id: gods:pantheon/old, name: Old Ones, source: Gods, text: Old gods. }\n")
            aWorld("lands", requires = "gods")
            aWorld("realm", requires = "lands")
            file("main/worlds/realm/deities/a.yaml", "- { id: realm:deity/sun, name: Sun, source: Realm, text: A god., pantheon: gods:pantheon/old }\n")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.unknownReferences()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a faction of a world the entry's world does not require is told`() {
        // Given
        val storage = aStorage {
            aWorld("guilds")
            file("main/worlds/guilds/factions/a.yaml", "- { id: guilds:faction/thieves, name: Thieves, source: Guilds, text: A guild. }\n")
            aWorld("realm")
            file("main/worlds/realm/npcs/a.yaml", "- { id: realm:npc/rogue, name: Rogue, source: Realm, text: A rogue., faction: guilds:faction/thieves }\n")
        }
        val expected = listOf(Issue("realm", "main/worlds/realm/npcs/a.yaml", "unknown reference \"guilds:faction/thieves\""))

        // When
        val actual = storage.unknownReferences()

        // Then
        assertEquals(expected, actual)
    }

    // A world plugin [id] under main/worlds, requiring the world plugin [requires] where one is named.
    private fun Storage.aWorld(id: String, requires: String? = null) {
        val needs = requires?.let { "requires:\n  - plugin: $it\n    version: ^1\n" }.orEmpty()
        file("main/worlds/$id/plugin.yaml", "id: $id\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n$needs")
    }

    // The references the check tells unknown.
    private fun Storage.unknownReferences(): List<Issue> =
        checked().findings.filterIsInstance<PackFinding.UnknownReference>().map { it.issue }
}
