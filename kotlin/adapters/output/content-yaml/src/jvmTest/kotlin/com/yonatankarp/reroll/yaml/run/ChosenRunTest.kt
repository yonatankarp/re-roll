package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// A run whose plugins are chosen is still refused for what the scan found wrong with their folders, and then for
// what their content holds; and a plugin asked for that is no adventure does not open.
class ChosenRunTest {
    @Test
    fun `what the scan found wrong with the plugins of a run comes before what their content holds`() {
        // Given
        val storage = aStorage {
            manifest("main/adventures/tale", requires = listOf("keep" to "^1"))
            story("main/adventures/tale")
            manifest("main/rules/keep")
            file("main/adventures/tale/run.sh")
            file("main/rules/keep/zz.exe")
            file("main/rules/keep/foes/a.yaml", "- 3\n")
        }
        val expected = listOf(
            Issue("keep", "main/rules/keep/zz.exe", "file type is not allowed"),
            Issue("tale", "main/adventures/tale/run.sh", "file type is not allowed"),
            Issue("keep", "main/rules/keep/foes/a.yaml", "0: Invalid input: expected object, received number"),
        )

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    // The story file is a symlink that leads nowhere: no file to read, so the story reads well without it.
    @Test
    fun `a run whose content reads well is refused for what the scan found`() {
        // Given
        val storage = aStorage {
            manifest("main/adventures/tale")
            story("main/adventures/tale")
            link("main/adventures/tale/npcs.yaml", "gone.yaml")
        }
        val expected = listOf(Issue("tale", "main/adventures/tale/npcs.yaml", "symlinks are not allowed"))

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    // What the scan found wrong with it is told first, and alone.
    @Test
    fun `a plugin asked for that is no adventure does not open`() {
        // Given
        val stores = listOf(
            aStorage { manifest("main/rules/keep") },
            aStorage {
                manifest("main/rules/keep")
                file("main/rules/keep/run.sh")
            },
        )
        val expected = listOf(
            listOf(told("keep", "Adventure \"keep\" is not loaded")),
            listOf(Issue("keep", "main/rules/keep/run.sh", "file type is not allowed")),
        )

        // When
        val actual = stores.map { it.source("main").issuesOf("keep") }

        // Then
        assertEquals(expected, actual)
    }

    // A difference: the old engine reads the content of the plugins that load all the same, and tells what it holds
    // after what is in the way of choosing them.
    @Test
    fun `a run whose plugins cannot be chosen is told only what is in the way of choosing them`() {
        // Given
        val storage = aStorage {
            manifest("main/adventures/tale", sdk = "^2")
            story("main/adventures/tale")
            file("main/adventures/tale/foes/a.yaml", "- 3\n")
        }
        val expected = listOf(told("tale", "needs SDK ^2, found 1.0.0"))

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }
}
