package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The ending's tally of the recorded smart bot's goblin ambushes from bot-0, played through the black box over the D&D
// adventures as they ship: each comes to its ending having defeated the four goblins and gained the hero a level, as
// the recorded game's ending counted them.
class DndTallyTest {
    @Test
    fun `the smart bots ambush at story ends counting four foes defeated and one level gained`() {
        // Given
        val expected = EndReason.Ending to listOf("4 foes defeated", "1 level gained")

        // When
        val actual = endOf("smart-story-bot-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the smart bots ambush at hard ends counting four foes defeated and one level gained`() {
        // Given
        val expected = EndReason.Ending to listOf("4 foes defeated", "1 level gained")

        // When
        val actual = endOf("smart-hard-bot-0")

        // Then
        assertEquals(expected, actual)
    }

    /** How the goblin ambush's case [name] ended once its last command is played, and the tally it then shows. */
    private fun endOf(name: String): Pair<EndReason?, List<String>?> =
        watchedCases.single { it.case.listed.pack == "dnd" && it.case.listed.name == name }.played.last().second
            .let { it?.ended to it?.tally }
}
