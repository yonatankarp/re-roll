package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.check.PackFinding
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The D&D kinds the rules do not read yet that name other entries, a monster family its members and a lair its owners,
// name only entries the plugin's run holds.
class DndCheckReferencesTest {
    @Test
    fun `a monster family's member and a lair's owner the run does not hold are told`() {
        // Given
        val storage = Files.createTempDirectory("dnd-check").apply {
            write("plugins/rules/den/plugin.yaml", "id: den\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: private\n")
            write(
                "plugins/rules/den/monster-families/a.yaml",
                "- { id: den:monster-family/wolves, name: Wolves, source: Den, text: Wolves., members: [den:monster/dire-wolf] }\n",
            )
            write("plugins/rules/den/lairs/a.yaml", "- { id: den:lair/cave, name: Cave, source: Den, text: A cave., owners: [den:monster/alpha] }\n")
        }
        val expected = listOf(
            Issue("den", "plugins/rules/den/monster-families/a.yaml", "unknown reference \"den:monster/dire-wolf\""),
            Issue("den", "plugins/rules/den/lairs/a.yaml", "unknown reference \"den:monster/alpha\""),
        )

        // When
        val actual = dndCheck(storage, listOf("plugins")).findings.filterIsInstance<PackFinding.UnknownReference>().map { it.issue }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a ruling rules on is not held to the run`() {
        // Given
        val storage = Files.createTempDirectory("dnd-check").apply {
            write("plugins/rules/den/plugin.yaml", "id: den\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: private\n")
            write("plugins/rules/den/rulings/a.yaml", "- { id: den:ruling/howl, name: Howl?, source: Den, text: Yes., about: [den:spell/howl] }\n")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = dndCheck(storage, listOf("plugins")).findings.filterIsInstance<PackFinding.Broken>().map { it.issue }

        // Then
        assertEquals(expected, actual)
    }

    private fun Path.write(file: String, text: String) {
        resolve(file).createParentDirectories().writeText(text)
    }
}
