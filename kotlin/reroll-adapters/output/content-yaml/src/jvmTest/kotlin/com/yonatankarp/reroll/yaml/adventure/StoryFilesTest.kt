package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals

private val NO_START = inAdventure("adventure.yaml", "unknown scene \"start\"") +
    inAdventure("scenes.yaml", "no reachable ending: at least one scene must have no choices")

// Each story file but adventure.yaml is a list of items. One with nothing in it holds none, as does one that cannot
// be read, which is told so; only an adventure with no scenes.yaml at all is told it needs one.
class StoryFilesTest {
    @Test
    fun `a story file that is not a list is told so and holds no items`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "scenes.yaml" to "a: 1\n", "npcs.yaml" to "x\n", "factions.yaml" to "1\n", "secrets.yaml" to "true\n",
                "variants.yaml" to "{}\n", "beats.yaml" to "'[]'\n", "encounters.yaml" to "a: 1\n",
            ),
        )
        val expected = listOf("scenes", "npcs", "factions", "secrets", "variants", "beats", "encounters")
            .flatMap { inAdventure("$it.yaml", "must be a list") } + NO_START

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story file with nothing in it holds no items`() {
        // Given
        val storage = anAdventure(
            mapOf(
                "npcs.yaml" to "", "factions.yaml" to "# none\n", "secrets.yaml" to "~\n", "variants.yaml" to "[]\n",
                "beats.yaml" to "", "encounters.yaml" to "",
            ),
        )
        val expected = emptyList<Issue>()

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure is told it needs scenes only when it has no scenes file`() {
        // Given
        val storages = listOf(
            anAdventureWith("scenes.yaml", ""),
            anAdventureWith("scenes.yaml", null),
            anAdventureWith("scenes.yaml", "- [\n"),
            anAdventure(mapOf("scenes.yaml" to null)) { link("$A/scenes.yaml", "gone.yaml") },
        )
        val expected = listOf(
            NO_START,
            inAdventure("scenes.yaml", "file is required") + NO_START,
            inAdventure("scenes.yaml", "cannot read") + NO_START,
            NO_START,
        )

        // When
        val actual = storages.map { it.read().issues() }

        // Then
        assertEquals(expected, actual)
    }
}
