package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.blackbox.Command
import com.yonatankarp.reroll.blackbox.Pick
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The ending's tally of the recorded smart bot's goblin ambush from bot-0 at story, played through the black box over
// the D&D adventures as they ship: it comes to its ending having defeated the four goblins and gained the hero a level,
// as the recorded game's ending counted them. The case answers the one spell the recording asked at level 2, where the
// wizard's book learns two here, so its second, which rolls nothing, is answered after it (#312 W1).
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

    /** How the goblin ambush's case [name] ended once its last command is played, and the tally it then shows. */
    private fun endOf(name: String): Pair<EndReason?, List<String>?> {
        val case = watchedCases.single { it.case.listed.pack == "dnd" && it.case.listed.name == name }.case
        val commands = case.commands.flatMap { if (it == LEVEL_SPELL) listOf(it, BOOK_SECOND_SPELL, PREPARED) else listOf(it) }
        return case.playedWatched(commands).last().second.let { it?.ended to it?.tally }
    }

    private companion object {
        /** The spell the case answers at level 2. */
        val LEVEL_SPELL = Command.Choose(Pick.Text("srd52:spell/charm-person"))

        /** The second spell the book learns at level 2. */
        val BOOK_SECOND_SPELL = Command.Choose(Pick.Text("srd52:spell/chromatic-orb"))

        /** The spell the wizard prepares of the two, the first, which its book prepared by default before it chose. */
        val PREPARED = Command.Choose(Pick.Text("srd52:spell/charm-person"))
    }
}
