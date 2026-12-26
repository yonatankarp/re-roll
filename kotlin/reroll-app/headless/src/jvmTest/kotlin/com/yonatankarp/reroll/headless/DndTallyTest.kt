package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The ending's tally of the recorded smart bot's goblin ambush from bot-1 at normal, its commands played through the
// black box over the D&D adventures as they ship: it comes to its ending having defeated the four goblins and gained
// the hero a level. Its log leaves the recording at companion Bram's Sleep (#285, half a square), yet every command is
// still answered. Bot-0 at story played this until #285: there the hero's Sleep catches one goblin of two, and the run
// stops at a command no longer offered.
class DndTallyTest {
    @Test
    fun `the smart bots ambush at normal ends counting four foes defeated and one level gained`() {
        // Given
        val expected = EndReason.Ending to listOf("4 foes defeated", "1 level gained")

        // When
        val actual = endOf("smart-normal-bot-1")

        // Then
        assertEquals(expected, actual)
    }

    /** How the goblin ambush's case [name] ended once its last command is played, and the tally it then shows. */
    private fun endOf(name: String): Pair<EndReason?, List<String>?> {
        val case = watchedCases.single { it.case.listed.pack == "dnd" && it.case.listed.name == name }.case
        return case.playedWatched(case.commands).last().second.let { it?.ended to it?.tally }
    }
}
