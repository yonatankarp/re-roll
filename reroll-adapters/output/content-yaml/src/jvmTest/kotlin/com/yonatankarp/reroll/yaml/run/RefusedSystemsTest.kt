package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.kernel.content.Issue
import kotlin.test.Test
import kotlin.test.assertEquals

// A ring of requirements is met following them, so it is told before what the scan found; a rule system that cannot
// be the one a run is played under is told after it.
class RefusedSystemsTest {
    @Test
    fun `a ring of requirements is told through the plugin that closes it`() {
        // Given
        val storage = aTale {
            manifest("main/adventures/tale", requires = listOf("ring" to "^1"))
            manifest("main/rules/ring", requires = listOf("tale" to "^1"))
        }
        val expected = listOf(told("tale", "dependency cycle through \"ring\""))

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ring of requirements comes before what the scan found wrong with a plugin in it`() {
        // Given
        val storage = aTale {
            manifest("main/adventures/tale", requires = listOf("ring" to "^1"))
            manifest("main/rules/ring", requires = listOf("tale" to "^1"))
            file("main/rules/ring/x.exe")
        }
        val expected = listOf(
            told("tale", "dependency cycle through \"ring\""),
            Issue("ring", "main/rules/ring/x.exe", "file type is not allowed"),
        )

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `plugins of several rule systems are told every system they name`() {
        // Given
        val storage = aTale {
            manifest("main/adventures/tale", requires = listOf("cards" to "^1", "coins" to "^1"))
            manifest("main/rules/cards", system = "cards@^1")
            manifest("main/rules/coins", system = "coins@^1")
        }
        val expected = listOf(told("cards", "a run uses one system, found: cards, coins, d6"))

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `several rule systems come after what the scan found wrong with a plugin of the run`() {
        // Given
        val storage = aTale {
            manifest("main/adventures/tale", requires = listOf("c" to "^1"))
            manifest("main/rules/c", system = "alpha@^1")
            file("main/rules/c/x.exe")
        }
        val expected = listOf(
            Issue("c", "main/rules/c/x.exe", "file type is not allowed"),
            told("c", "a run uses one system, found: alpha, d6"),
        )

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system that is not installed is told to each plugin that names it after what the scan found`() {
        // Given
        val storage = aTale {
            manifest("main/adventures/tale", system = "cards@^1", requires = listOf("cards" to "^1"))
            manifest("main/rules/cards", system = "cards@^1")
            file("main/rules/cards/run.sh")
        }
        val expected = listOf(
            Issue("cards", "main/rules/cards/run.sh", "file type is not allowed"),
            told("cards", "unknown system \"cards\""),
            told("tale", "unknown system \"cards\""),
        )

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }
}
