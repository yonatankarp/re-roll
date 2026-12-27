package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.run.manifest
import kotlin.test.Test
import kotlin.test.assertEquals

// The entries of a kind not read yet that name others, as a sidekick class its features level by level, name only
// entries the plugin's run holds.
class ReferenceCheckTest {
    @Test
    fun `an id a level names that the run does not hold is told and one it holds is not`() {
        // Given
        val storage = aStorage {
            manifest(KEEP)
            file("$KEEP/foes/a.yaml", "- { id: keep:foe/x }\n")
            file("$KEEP/sidekicks/a.yaml", "- { id: keep:sidekick/guard, levels: [{ features: [keep:foe/x] }, { features: [keep:foe/gone] }] }\n")
        }
        val expected = listOf(Issue("keep", "$KEEP/sidekicks/a.yaml", "unknown reference \"keep:foe/gone\""))

        // When
        val actual = storage.checked(unread = mapOf("sidekicks" to "sidekick"), references = listOf(UnreadReference("sidekicks", listOf("levels", "features"))))
            .findings.filterIsInstance<PackFinding.Broken>().map { it.issue }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id of a kind no rule reads that the run's plugins declare is held`() {
        // Given
        val storage = aStorage {
            manifest(BASE)
            file("$BASE/boons/a.yaml", "- { id: base:boon/luck }\n")
            manifest(KEEP, requires = listOf("base" to "^1"))
            file("$KEEP/sidekicks/a.yaml", "- { id: keep:sidekick/guard, levels: [{ features: [base:boon/luck, keep:boon/gone] }] }\n")
        }
        val expected = listOf(Issue("keep", "$KEEP/sidekicks/a.yaml", "unknown reference \"keep:boon/gone\""))

        // When
        val actual = storage.checked(
            unread = mapOf("sidekicks" to "sidekick", "boons" to "boon"),
            references = listOf(UnreadReference("sidekicks", listOf("levels", "features"))),
        ).findings.filterIsInstance<PackFinding.Broken>().map { it.issue }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val KEEP = "main/rules/keep"
        const val BASE = "main/rules/base"
    }
}
