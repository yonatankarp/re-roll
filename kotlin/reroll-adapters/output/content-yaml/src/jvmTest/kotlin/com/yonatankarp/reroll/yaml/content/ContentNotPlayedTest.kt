package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.adventure.A
import com.yonatankarp.reroll.yaml.adventure.anAdventure
import com.yonatankarp.reroll.yaml.adventure.read
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// What the rule system reads and does not play yet is told with the content, at its place in its file, and refuses
// nothing. The d6 stand-ins tell a foe's menace, and a key `later` in any of the system's parts of a story.
class ContentNotPlayedTest {
    @Test
    fun `a piece an entry does not play is told at its place in its file`() {
        // Given
        val storage = aShelfOfBooks {
            file("plugins/rules/zed/foes/a.yaml", "- { id: zed:foe/k, name: K }\n- { id: zed:foe/m, name: M, menace: 1 }\n")
        }
        val expected = listOf(notPlayed("zed", "plugins/rules/zed/foes/a.yaml", "1.menace", "menace"))

        // When
        val actual = storage.read("tale").notPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pieces are told plugin by plugin as they load file by file and item by item`() {
        // Given
        val storage = aShelfOfBooks {
            file("plugins/rules/zed/foes/a.yaml", "- { id: zed:foe/m, name: M, menace: 1 }\n- { id: zed:foe/n, menace: 2 }\n")
            file("plugins/rules/zed/foes/b.yaml", "- { id: zed:foe/o, menace: 3 }\n")
            file("plugins/rules/amber/foes/a.yaml", "- { id: amber:foe/p, menace: 4 }\n")
            file("plugins/adventures/tale/foes/a.yaml", "- { id: tale:foe/q, menace: 5 }\n")
        }
        val expected = listOf(
            notPlayed("amber", "plugins/rules/amber/foes/a.yaml", "0.menace", "menace"),
            notPlayed("zed", "plugins/rules/zed/foes/a.yaml", "0.menace", "menace"),
            notPlayed("zed", "plugins/rules/zed/foes/a.yaml", "1.menace", "menace"),
            notPlayed("zed", "plugins/rules/zed/foes/b.yaml", "0.menace", "menace"),
            notPlayed("tale", "plugins/adventures/tale/foes/a.yaml", "0.menace", "menace"),
        )

        // When
        val actual = storage.read("tale").notPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a piece of an entry that plays as another is told after every plugin's own as it is filled`() {
        // Given
        val storage = aShelfOfBooks {
            file(
                "plugins/adventures/tale/foes/a.yaml",
                "- { id: tale:foe/twin, playsAs: zed:foe/m }\n- { id: tale:foe/own, menace: 6 }\n",
            )
        }
        val expected = listOf(
            notPlayed("zed", "plugins/rules/zed/foes/a.yaml", "0.menace", "menace"),
            notPlayed("tale", "plugins/adventures/tale/foes/a.yaml", "1.menace", "menace"),
            notPlayed("tale", "plugins/adventures/tale/foes/a.yaml", "0.menace", "menace"),
        )

        // When
        val actual = storage.read("tale").notPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a piece of the system's predicate effect or check is told where its part is in the order the system is asked`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "scenes.yaml" to "- id: start\n  text: S\n  choices:\n" +
                    "    - { label: Go, when: { kind: system, predicate: 'd6:hasLuck', args: { atLeast: 1, later: 1 } }, " +
                    "effects: [{ kind: system, effect: 'd6:gainLuck', args: { amount: 1, later: 1 } }, { kind: goto, scene: end }] }\n" +
                    "    - { label: Roll, check: { risk: low, later: 1 }, results: { notMiss: [{ kind: goto, scene: end }], " +
                    "miss: [{ kind: goto, scene: end }] } }\n" +
                    "- { id: end, text: E }\n",
            ),
        )
        val scenes = "$A/scenes.yaml"
        val expected = listOf(
            notPlayed("a", scenes, "d6:hasLuck.later", "later"),
            notPlayed("a", scenes, "d6:gainLuck.later", "later"),
            notPlayed("a", scenes, "start.check.later", "later"),
        )

        // When
        val actual = storage.read().notPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a piece of an encounter is told at the encounter's place in its file before what happens when it ends`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "encounters.yaml" to "- { id: e, foes: [a:foe/x] }\n" +
                    "- { id: f, foes: [a:foe/x], later: 1, onVictory: [{ kind: system, effect: 'd6:gainLuck', " +
                    "args: { amount: 1, later: 1 } }] }\n",
                "foes/a.yaml" to "- { id: a:foe/x, name: X }\n",
            ),
        )
        val encounters = "$A/encounters.yaml"
        val expected = listOf(
            notPlayed("a", encounters, "1.later", "later"),
            notPlayed("a", encounters, "d6:gainLuck.later", "later"),
        )

        // When
        val actual = storage.read().notPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the story's pieces are told after those of its plugin's entries`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "encounters.yaml" to "- { id: e, foes: [a:foe/x], later: 1 }\n",
                "foes/a.yaml" to "- { id: a:foe/x, name: X, menace: 1 }\n",
            ),
        )
        val expected = listOf(
            notPlayed("a", "$A/foes/a.yaml", "0.menace", "menace"),
            notPlayed("a", "$A/encounters.yaml", "0.later", "later"),
        )

        // When
        val actual = storage.read().notPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a piece of the story is told of the adventure's plugin and file whatever plugin loads first`() {
        // Given
        val storage = aShelfOfBooks {
            file(
                "plugins/adventures/tale/scenes.yaml",
                "- id: start\n  text: S\n  choices:\n" +
                    "    - { label: Roll, check: { risk: low, later: 1 }, results: { notMiss: [{ kind: goto, scene: end }], " +
                    "miss: [{ kind: goto, scene: end }] } }\n" +
                    "- { id: end, text: E }\n",
            )
        }
        val expected = listOf(
            notPlayed("zed", "plugins/rules/zed/foes/a.yaml", "0.menace", "menace"),
            notPlayed("tale", "plugins/adventures/tale/scenes.yaml", "start.check.later", "later"),
        )

        // When
        val actual = storage.read("tale").notPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a piece of the system's predicate in a beat is told in the beats file`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "beats.yaml" to "- { id: b, scene: start, when: { kind: system, predicate: 'd6:hasLuck', " +
                    "args: { atLeast: 1, later: 1 } } }\n",
            ),
        )
        val expected = listOf(notPlayed("a", "$A/beats.yaml", "d6:hasLuck.later", "later"))

        // When
        val actual = storage.read().notPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a piece not played yet cannot go unnamed`() {
        // Given
        val expected = "A piece not played yet is named"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Content.NotPlayed(PluginId.of("a"), "$A/scenes.yaml", "start.check", " ")
        }.message

        // Then
        assertEquals(expected, actual)
    }

    private fun notPlayed(plugin: String, file: String, at: String, piece: String) =
        Content.NotPlayed(PluginId.of(plugin), file, at, piece)
}
