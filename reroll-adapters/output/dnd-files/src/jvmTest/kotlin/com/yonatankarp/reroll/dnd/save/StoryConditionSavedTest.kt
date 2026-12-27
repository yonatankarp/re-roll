package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import kotlin.test.Test
import kotlin.test.assertEquals

// A condition the story left for the next fight, as a save holds it: one no run could have written is malformed where
// it stands.

private const val THE_EVENT = "save.log.0.events.1"

class StoryConditionSavedTest {
    @Test
    fun `a story fear held without its source is malformed`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.effects.0"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(applying("""{"kind":"dnd5.5e:storyCondition","condition":"Frightened","who":"Player"}""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition left for the next fight for no rounds is malformed`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.pending"))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith("""{"kind":"dnd5.5e:conditionPending","actor":"player","pending":{"condition":"Poisoned","rounds":0}}"""),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear left of a stat block the content does not hold is malformed at its source`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.pending.of"))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith(
                """{"kind":"dnd5.5e:conditionPending","actor":"player","pending":{"condition":"Frightened","of":"srd52:monster/no-such-thing"}}""",
            ),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear left for the next fight without its source is malformed`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.pending"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith("""{"kind":"dnd5.5e:conditionPending","actor":"player","pending":{"condition":"Frightened"}}"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poison left for the next fight with a source is malformed`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.pending"))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith("""{"kind":"dnd5.5e:conditionPending","actor":"player","pending":{"condition":"Poisoned","of":"srd52:monster/goblin-warrior"}}"""),
        )

        // Then
        assertEquals(expected, actual)
    }
}
