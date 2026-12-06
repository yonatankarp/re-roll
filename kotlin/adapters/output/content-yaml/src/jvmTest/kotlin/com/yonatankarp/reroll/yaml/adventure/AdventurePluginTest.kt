package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.content.issues
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// An adventure's plugin is read file by file as the scan lists them: its story files where they come, among its
// content; a YAML file of its own folder that is no story file is unknown. Its adventure is put together once its
// files are read, and what that adventure names of the run's content is held, with no file, to what the plugin may
// name, after every entry's names.
class AdventurePluginTest {
    @Test
    fun `the files of an adventures own folder are read where they are listed among its content`() {
        // Given
        val storage = aStorage {
            d6Plugin(A)
            file("$A/README.md", "x")
            file("$A/extra.yaml", "[]\n")
            file("$A/Scenes.yaml", "[]\n")
            file("$A/foes/a.yaml", "- { id: a:foe/x, name: X, menace: 1 }\n- 3\n")
            file("$A/npcs.yaml", "- [\n")
            file("$A/zz.yaml", "x\n")
            file("$A/zz.txt", "x")
            file("$A/encounters.yaml", "- { id: e, foes: [a:foe/x, a:foe/nope] }\n")
        }
        val expected = inAdventure("Scenes.yaml", "unknown file") + inAdventure("extra.yaml", "unknown file") +
            inAdventure("foes/a.yaml", "1: Invalid input: expected object, received number") +
            inAdventure("npcs.yaml", "cannot read") + inAdventure("zz.yaml", "unknown file") +
            inAdventure("adventure.yaml", "Invalid input: expected object, received undefined") +
            inAdventure("scenes.yaml", "file is required") +
            listOf(Issue("a", null, "unknown reference \"a:foe/nope\""))

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story file in a rules plugin is an unknown file`() {
        // Given
        val storage = aStorage {
            d6Plugin("plugins/rules/r")
            file("plugins/rules/r/scenes.yaml", "[]\n")
            file("plugins/rules/r/adventure.yaml", "x\n")
            file("plugins/rules/r/notes.md", "x")
        }
        val expected = listOf(
            Issue("r", "plugins/rules/r/adventure.yaml", "unknown file"),
            Issue("r", "plugins/rules/r/scenes.yaml", "unknown file"),
        )

        // When
        val actual = storage.read("r").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the library will not declare is told before the adventure and what the adventure names after it`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "foes/a.yaml" to "- { id: a:foe/x, name: X, menace: 1 }\n- { id: a:foe/x, name: X, menace: 1 }\n" +
                    "- { id: b:foe/y, name: Y, menace: 1 }\n",
                "scenes.yaml" to "- { id: start, text: S }\n- { id: island, text: I }\n",
                "encounters.yaml" to "- { id: e, foes: [a:foe/nope] }\n",
                "npcs.yaml" to "- { id: n, name: N, pronouns: p, motive: m, statsId: a:foe/also-nope }\n",
            ),
        )
        val expected = inAdventure(
            "foes/a.yaml",
            "duplicate id \"a:foe/x\"",
            "id \"b:foe/y\" must start with \"a:foe/\"",
        ) + inAdventure("scenes.yaml", "scene \"island\" is unreachable") + listOf(
            Issue("a", null, "unknown reference \"a:foe/nope\""),
            Issue("a", null, "unknown reference \"a:foe/also-nope\""),
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    // A refused adventure is told the rest of what is wrong with it in the same go: what its parts that read well name.
    @Test
    fun `what an adventure that does not hold together names is checked all the same`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "adventure.yaml" to null,
                "scenes.yaml" to "- { id: start, text: S, choices: [{ label: Go, effects: [{ kind: system, " +
                    "effect: 'd6:gainLuck', args: { amount: 1 } }, { kind: goto, scene: nope }] }] }\n",
                "encounters.yaml" to "- { id: e, foes: [a:foe/nope, r:foe/far] }\n",
                "npcs.yaml" to "- { id: n, name: N, pronouns: p, motive: m, statsId: a:foe/also-nope }\n",
            ),
        ) { d6Plugin("plugins/rules/r") }
        val expected = inAdventure("adventure.yaml", "Invalid input: expected object, received undefined") +
            inAdventure("scenes.yaml", "unknown scene \"nope\"") + listOf(
                Issue("a", null, "unknown reference \"a:foe/nope\""),
                Issue("a", null, "unknown reference \"r:foe/far\""),
                Issue("a", null, "unknown reference \"a:foe/also-nope\""),
            )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    // b requires a and r; a, which loads first, requires nothing, so what it names of r is not its to name.
    @Test
    fun `a required adventure is checked first and held to what it requires itself`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "encounters.yaml" to "- { id: e, foes: [r:foe/x] }\n",
                "scenes.yaml" to "- { id: start, text: S }\n- { id: island, text: I }\n",
                "foes/a.yaml" to "- { id: a:foe/y, name: Y, menace: 1 }\n",
            ),
        ) {
            d6Plugin("plugins/rules/r")
            file("plugins/rules/r/foes/a.yaml", "- { id: r:foe/x, name: X, menace: 1 }\n")
            d6Plugin("plugins/adventures/b", requires = listOf("a", "r"))
            file("plugins/adventures/b/adventure.yaml", "title: B\nstartScene: begin\n")
            file("plugins/adventures/b/scenes.yaml", "- { id: begin, text: B }\n")
            file("plugins/adventures/b/encounters.yaml", "- { id: e, foes: [r:foe/x, a:foe/y, r:foe/nope] }\n")
        }
        val expected = inAdventure("scenes.yaml", "scene \"island\" is unreachable") + listOf(
            Issue("a", null, "reference \"r:foe/x\" needs its plugin in requires"),
            Issue("b", null, "unknown reference \"r:foe/nope\""),
        )

        // When
        val actual = storage.read("b").issues()

        // Then
        assertEquals(expected, actual)
    }
}
