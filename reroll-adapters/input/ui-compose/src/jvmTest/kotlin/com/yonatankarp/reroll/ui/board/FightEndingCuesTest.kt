package com.yonatankarp.reroll.ui.board

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.ui.fixtures.CHIEF_TOKEN
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_ANSWER_TAKEN
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkFrom
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.tagged
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road fought from u8a with the first attack each turn offers, as recorded: the
// wizard's shortbow fells the chief, the last goblin standing, ending the fight, and the page after it is drawn with the
// fight held as it stood before the shot while the shot's cues play; and the fight's start, as the party walks into it.
@OptIn(ExperimentalTestApi::class)
class FightEndingCuesTest {
    private val theShot = RecordedView.of("combat-won").cues
    private val theRoundBefore = RecordedView.of("combat-round-two").combat
    private val theEnd = theOldRoadOn(Page.of(aWalkFrom("combat-round-two", "combat-won").walkedTo(THE_ANSWER_TAKEN))).copy(cues = theShot, held = theRoundBefore)
    private val readOut = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and
        SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    private fun ComposeUiTest.said(): String = onNode(readOut).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

    private fun ComposeUiTest.shown(text: String): Int = onAllNodesWithText(text).fetchSemanticsNodes().size

    @Test
    fun `the chief going down is read out in the systems words`() = inADesktopWindow {
        // Given
        mainClock.autoAdvance = false
        setContent { aPlay(theEnd) }
        val expected = "Goblin Chief is defeated."

        // When
        mainClock.advanceTimeBy(TO_THE_CHIEF_DOWN + A_MOMENT)
        val actual = said()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `victory is told across the board once the chief is down`() = inADesktopWindow {
        // Given
        mainClock.autoAdvance = false
        setContent { aPlay(theEnd) }
        val expected = 1

        // When
        mainClock.advanceTimeBy(TO_THE_END + A_MOMENT)
        val actual = shown(VICTORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight the shot ended stays on the page while its cues play`() = inADesktopWindow {
        // Given
        mainClock.autoAdvance = false
        setContent { aPlay(theEnd) }
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = tagged(BOARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight ended leaves the page once its cues are put away`() = inADesktopWindow {
        // Given
        setContent { aPlay(theEnd.copy(cues = emptyList())) }
        val expected = 0

        // When
        waitForIdle()
        val actual = tagged(BOARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each of the shots cues is heard as it begins, in turn`() = inADesktopWindow {
        // Given
        val heard = mutableListOf<Cue>()
        mainClock.autoAdvance = false
        setContent { aPlay(theEnd, onBeginCue = { heard += theEnd.cues[it] }) }
        val expected = theShot

        // When
        mainClock.advanceTimeBy(TO_THE_END + A_MOMENT)
        val actual = heard.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is heard while the players own dice are on the table`() = inADesktopWindow {
        // Given
        val heard = mutableListOf<Cue>()
        mainClock.autoAdvance = false
        setContent { aPlay(theEnd.copy(thrown = listOf(theShot.filterIsInstance<Cue.Rolled>().single().roll)), onBeginCue = { heard += theEnd.cues[it] }) }
        val expected = emptyList<Cue>()

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = heard.toList()

        // Then
        assertEquals(expected, actual)
    }

    /** The page after the shot, its cues put away by a press as the holder puts them away, the choices taken kept in [taken]. */
    private fun ComposeUiTest.theEndPlayed(taken: MutableList<String>) {
        var screen by mutableStateOf(theEnd)
        setContent {
            aPlay(
                screen,
                onChoose = { choice: ChoiceGroup.Choice -> taken += choice.label },
                onPutAwayTheCues = { screen = screen.copy(cues = emptyList(), held = null) },
            )
        }
    }

    @Test
    fun `carry on pressed slowly while the fight ended is held still carries on`() = inADesktopWindow {
        // Given
        val taken = mutableListOf<String>()
        mainClock.autoAdvance = false
        theEndPlayed(taken)
        mainClock.advanceTimeBy(PAGE_TURNED)
        val expected = listOf(CARRY_ON)

        // When
        onNodeWithText(CARRY_ON).performTouchInput {
            down(center)
            advanceEventTime(A_PRESS)
        }
        // The frames between the press and its release are drawn, as they are under a hand.
        mainClock.advanceTimeBy(A_PRESS)
        tagged(BOARD)
        onNodeWithText(CARRY_ON).performTouchInput { up() }
        waitForIdle()
        val actual = taken.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first number key while the fight ended is held puts the cues away and carries on`() = inADesktopWindow {
        // Given
        val taken = mutableListOf<String>()
        mainClock.autoAdvance = false
        theEndPlayed(taken)
        mainClock.advanceTimeBy(PAGE_TURNED)
        val expected = listOf(CARRY_ON)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = taken.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief reads as he stood while the players own dice are on the table`() = inADesktopWindow {
        // Given
        val fall = theShot.filterIsInstance<Cue.Down>().single()
        mainClock.autoAdvance = false
        setContent { aPlay(theEnd.copy(cues = listOf(fall), thrown = listOf(theShot.filterIsInstance<Cue.Rolled>().single().roll))) }
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = onAllNodes(hasContentDescription(BLOODIED, substring = true), useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fights start is told across the board`() = inADesktopWindow {
        // Given
        mainClock.autoAdvance = false
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-begun"))).copy(cues = RecordedView.of("combat-begun").cues)) }
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown(ROLL_FOR_INITIATIVE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc while the plate and the cues both show puts away only the plate`() = inADesktopWindow {
        // Given
        var plate = 0
        var cues = 0
        mainClock.autoAdvance = false
        val theChief = listOf(Combat.Fighter.Kind("Goblin Chief", CHIEF_TOKEN))
        setContent { aPlay(theEnd.copy(sighted = theChief), onPutAwayTheSight = { plate += 1 }, onPutAwayTheCues = { cues += 1 }) }
        mainClock.advanceTimeBy(PAGE_TURNED)
        val expected = 1 to 0

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        val actual = plate to cues

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The wizard's shot and the chief's wound, in milliseconds. */
        const val TO_THE_CHIEF_DOWN = 900L + 650L

        /** The shot, the wound and the chief going down, in milliseconds. */
        const val TO_THE_END = TO_THE_CHIEF_DOWN + 700L

        /** Room either side of a moment for the frames the board waits on as the page comes and between cues, in milliseconds. */
        const val A_MOMENT = 250L

        /** Long enough for the page to have turned in, in milliseconds. */
        const val PAGE_TURNED = 700L

        /** A press held long enough to land in frames apart from its release, in milliseconds. */
        const val A_PRESS = 150L

        /** The words under the chief before the shot. */
        const val BLOODIED = "Bloodied"

        /** The one choice of the page after the fight. */
        const val CARRY_ON = "Carry on"

        /** Frames enough for a press to be taken. */
        const val FRAMES = 3
    }
}
