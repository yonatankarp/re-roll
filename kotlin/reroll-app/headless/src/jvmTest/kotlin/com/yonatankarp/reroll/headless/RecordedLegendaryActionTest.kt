package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import kotlin.test.Test
import kotlin.test.assertEquals

// The unicorn's glade from its seed, at the first answer whose moment plays a Legendary Action, as this game recorded
// it: the board, the cues, the lines told and the rest of its screen are those recorded, the party's casters with the
// focus each sets out with added (StartingFocus.kt, #238).
class RecordedLegendaryActionTest {
    @Test
    fun `the board as the unicorn takes its charging horn is shown as recorded`() {
        // Given
        val expected = recordedInTheGlade("combat-legendary").at("combat")

        // When
        val actual = theGlade.combat.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the unicorn's charging horn plays as recorded`() {
        // Given
        val expected = recordedInTheGlade("combat-legendary").at("cues")

        // When
        val actual = theGlade.cues.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the lines told as the unicorn takes its charging horn are those recorded`() {
        // Given
        val expected = recordedInTheGlade("combat-legendary").at("lines")

        // When
        val actual = theGlade.lines.map { mapOf("kind" to it.kind.name, "text" to it.text) }

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the glade around the unicorn's charging horn is shown as recorded`() {
        // Given: everything else its screen draws, the adventure's card, scene, story, party, rolls and credits
        val recorded = recordedInTheGlade("combat-legendary")
        val keys = listOf("adventure", "sceneTitle", "scene", "story", "party", "credits", "unforgiving", "rolls")
        val expected = keys.associateWith { if (it == "party") withTheStartingFocus(recorded.at(it)) else recorded.at(it) }

        // When
        val card = ListAdventuresService(dndAdventures(repository, listOf(DND_PLUGINS, LEGENDARY_ADVENTURES)))().single { it.id == theGlade.adventure }
        val actual = mapOf(
            "adventure" to mapOf("id" to card.id.value, "title" to card.title, "blurb" to card.blurb, "levels" to card.levels, "cover" to card.cover?.toString()),
            "sceneTitle" to theGlade.sceneTitle,
            "scene" to theGlade.scene,
            "story" to theGlade.story.map { mapOf("kind" to it.kind.name, "text" to it.text) },
            "party" to theGlade.party.recorded(),
            "credits" to theGlade.credits,
            "unforgiving" to theGlade.unforgiving,
            "rolls" to theGlade.rolls.recordedRolls(),
        )

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }
}
