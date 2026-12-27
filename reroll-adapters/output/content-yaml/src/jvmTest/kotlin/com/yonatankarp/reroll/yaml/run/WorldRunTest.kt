package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.Version
import com.yonatankarp.reroll.yaml.plugin.Storage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// A run of the tale, which needs the book zed, which needs the realm, a world plugin. The realm is chosen and stamped
// with the run's plugins, and its lore is read by no rule system.
class WorldRunTest {
    private val realm = PluginId.of("realm")

    private fun aTaleOfTheRealm(place: String = "Keep", more: Storage.() -> Unit = {}) = aTale {
        world("main/worlds/realm")
        file("main/worlds/realm/places/core.yaml", "- { id: realm:place/keep, name: $place, text: T, source: Realm }\n")
        manifest("main/rules/zed", requires = listOf("realm" to "^1"))
        file("main/rules/zed/foes/a.yaml", "- { id: zed:foe/x, menace: 2 }\n")
        manifest("main/adventures/tale", requires = listOf("zed" to "^1"))
        more()
    }

    private fun Storage.stampsOfTheTale() = Tables().also { source("main", tables = it).open(PluginId.of("tale")) }
        .contents.single().plugins

    @Test
    fun `an adventure whose book needs a world plugin opens`() {
        // Given
        val expected = emptyList<Issue>()

        // When
        val actual = aTaleOfTheRealm().source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the world plugin is stamped with the run's plugins in the order they load`() {
        // Given
        val expected = listOf("realm", "zed", "tale").map { PluginId.of(it) to Version.of("1.0.0") }

        // When
        val actual = aTaleOfTheRealm().stampsOfTheTale().map { it.plugin to it.version }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lore changed in the world plugin changes its fingerprint`() {
        // Given
        val expected = aTaleOfTheRealm().stampsOfTheTale().single { it.plugin == realm }.fingerprint

        // When
        val actual = aTaleOfTheRealm(place = "Tower").stampsOfTheTale().single { it.plugin == realm }.fingerprint

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a folder of a world plugin that holds no world kind refuses the run`() {
        // Given
        val storage = aTaleOfTheRealm { file("main/worlds/realm/foes/a.yaml", "- { id: realm:foe/y, menace: 1 }\n") }
        val expected = listOf(Issue("realm", "main/worlds/realm/foes/a.yaml", "unknown content folder \"foes\" for system d6"))

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin's rulings are not read and refuse nothing`() {
        // Given
        val storage = aTaleOfTheRealm { file("main/rules/zed/rulings/core.yaml", "not: a list\n") }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    // Rulings are a world kind, so a world plugin's are its lore, read by no rule system: what the rule system leaves
    // unread in a rules plugin is not what lets a world's rulings by.
    @Test
    fun `a world plugin's rulings are its lore and refuse nothing`() {
        // Given
        val storage = aTaleOfTheRealm { file("main/worlds/realm/rulings/core.yaml", "not: a list\n") }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure's rulings and a rules plugin's other lore still refuse the run`() {
        // Given
        val storage = aTaleOfTheRealm {
            file("main/adventures/tale/rulings/core.yaml", "[]\n")
            file("main/rules/zed/places/core.yaml", "[]\n")
        }
        val expected = listOf(
            Issue("zed", "main/rules/zed/places/core.yaml", "unknown content folder \"places\" for system d6"),
            Issue("tale", "main/adventures/tale/rulings/core.yaml", "unknown content folder \"rulings\" for system d6"),
        )

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin that needs a book is refused in the game's words`() {
        // Given
        val storage = aTale {
            manifest("main/rules/zed")
            world("main/worlds/realm", requires = listOf("zed"))
            manifest("main/adventures/tale", requires = listOf("realm" to "^1"))
        }
        val expected = listOf(Issue("realm", null, "a world plugin can require only world plugins, not \"zed\""))

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run of a world plugin alone is refused in the game's words`() {
        // Given
        val expected = listOf(Issue("realm", null, "a run of world plugins only names no system"))

        // When
        val actual = aTaleOfTheRealm().source("main").issuesOf("realm")

        // Then
        assertEquals(expected, actual)
    }
}
