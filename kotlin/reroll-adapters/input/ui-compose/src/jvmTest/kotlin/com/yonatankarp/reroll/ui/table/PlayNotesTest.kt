package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.DETAILS
import com.yonatankarp.reroll.ui.fixtures.NO_ATTIC
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TRY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.UNDO
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.Notice
import kotlin.test.Test
import kotlin.test.assertEquals

// What the game page tells of the game at work, of a choice taken back and of what failed, and how it is read out.
@OptIn(ExperimentalTestApi::class)
class PlayNotesTest {
    private val refused = PlayScreen(cardOf(THE_OLD_ROAD), PlayScreen.Run.Refused(Notice(CANNOT_BE_PLAYED, listOf(NO_ATTIC))))

    @Test
    fun `a run that could not be begun offers try again, which sends it up`() = inADesktopWindow {
        // Given
        var again = 0
        setContent { aPlay(refused, onPlayAgain = { again++ }) }
        val expected = 1

        // When
        onNodeWithText(TRY_AGAIN).performClick()
        val actual = again

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run being opened for more than a moment says so, when the reader is next free`() = inADesktopWindow {
        // Given
        setContent { aPlay(PlayScreen(cardOf(THE_OLD_ROAD), busy = true)) }
        val expected = LiveRegionMode.Polite

        // When
        val actual = onNodeWithText(OPENING).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer worked on for more than a moment is told as the game at work`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(busy = true)) }
        val expected = listOf(1, 0)

        // When
        val actual = listOf(ONE_MOMENT, OPENING).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page not being worked on says nothing of work`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road")) }
        val expected = listOf(0, 0)

        // When
        val actual = listOf(ONE_MOMENT, OPENING).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice taken back is told when the reader is next free`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(note = PlayScreen.Note.Undone)) }
        val expected = LiveRegionMode.Polite

        // When
        val actual = onNodeWithText(UNDONE).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure changed since the save is told when the reader is next free`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(note = PlayScreen.Note.Changed(listOf(CHANGED)))) }
        val expected = LiveRegionMode.Polite

        // When
        val actual = onNodeWithText(CHANGED).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that failed says so plainly, what went wrong folded under details`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(note = PlayScreen.Note.Failed(WHAT_WENT_WRONG))) }
        val expected = listOf(true, false, true)

        // When
        val folded = listOf(shows(DID_NOT_WORK), shows(WHAT_WENT_WRONG))
        onNodeWithText(DETAILS).performClick()
        val actual = folded + shows(WHAT_WENT_WRONG)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with z and command with z each take back the last choice`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadAt("road"), onUndo = { pressed += UNDO }) }
        val expected = listOf(UNDO, UNDO)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
        onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.MetaLeft) { pressKey(Key.Z) } }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu's undo is offered where the last choice can be taken back, and sends it up`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadOn(Page.of(aWalkOnTheOldRoad(forgiving = true).walkedTo("fight")), open = PlayScreen.Open.Menu), onUndo = { pressed += UNDO }) }
        val expected = listOf(UNDO)

        // When
        onNodeWithText(UNDO).performClick()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val WHAT_WENT_WRONG = "the disk could not be read"
        const val CHANGED = "The old road has changed since this game was saved."
    }
}
