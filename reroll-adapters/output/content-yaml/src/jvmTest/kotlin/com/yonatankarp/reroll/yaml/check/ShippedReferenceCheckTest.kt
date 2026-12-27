package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.run.manifest
import kotlin.test.Test
import kotlin.test.assertEquals

// A plugin shipped with the game plays without the books, so every content id its own entries name, read by the rules
// or not, is one its run holds.
class ShippedReferenceCheckTest {
    @Test
    fun `an id a shipped plugin's entry names that its run does not hold is told`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/foes/a.yaml", "- { id: keep:foe/x, summons: [keep:foe/x, keep:foe/gone] }\n")
        }
        val expected = listOf(Issue("keep", "$KEEP/foes/a.yaml", "unknown reference \"keep:foe/gone\""))

        // When
        val actual = storage.broken()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id of a plugin the shipped plugin requires that its run holds is not told`() {
        // Given
        val storage = aStorage {
            manifest(BASE)
            file("$BASE/foes/a.yaml", "- { id: base:foe/y }\n")
            manifest(KEEP, requires = listOf("base" to "^1"))
            file("$KEEP/foes/a.yaml", "- { id: keep:foe/x, summons: [{ foe: base:foe/y }] }\n")
        }

        // When
        val actual = storage.broken()

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `an id of a book a shipped plugin does not require is told`() {
        // Given
        val storage = aStorage {
            manifest(BASE)
            file("$BASE/foes/a.yaml", "- { id: base:foe/y }\n")
            manifest(KEEP)
            file("$KEEP/foes/a.yaml", "- { id: keep:foe/x, summons: [base:foe/y] }\n")
        }
        val expected = listOf(Issue("keep", "$KEEP/foes/a.yaml", "unknown reference \"base:foe/y\""))

        // When
        val actual = storage.broken()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id a private plugin's entry names that its run does not hold is not told`() {
        // Given
        val storage = aStorage {
            file("$KEEP/plugin.yaml", "id: keep\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\ndistribution: private\n")
            file("$KEEP/foes/a.yaml", "- { id: keep:foe/x, summons: [other:foe/gone] }\n")
        }

        // When
        val actual = storage.broken()

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `text that is no content id is not told`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/foes/a.yaml", "- { id: keep:foe/x, text: \"Note: see page 12/13\", name: Gone }\n")
        }

        // When
        val actual = storage.broken()

        // Then
        assertEquals(emptyList(), actual)
    }

    private fun Storage.broken(): List<Issue> =
        checked().findings.filterIsInstance<PackFinding.Broken>().map { it.issue }

    private companion object {
        const val KEEP = "main/rules/keep"
        const val BASE = "main/rules/base"
    }
}
