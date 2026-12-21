package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import com.yonatankarp.reroll.ui.fixtures.BACK_TO_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.DETAILS
import com.yonatankarp.reroll.ui.fixtures.KEEP_PLAYING
import com.yonatankarp.reroll.ui.fixtures.RESTART
import com.yonatankarp.reroll.ui.fixtures.SAVE
import com.yonatankarp.reroll.ui.fixtures.SAVE_THE_GAME
import com.yonatankarp.reroll.ui.fixtures.START_AGAIN
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.pressOnTheBar
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// Saving and starting again from the game screen, on the old road.
@OptIn(ExperimentalTestApi::class)
class PlaySavingTest {
    private fun ComposeUiTest.shows(text: String): Boolean =
        onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    /** Whether the control read out as [name], on the bar or in the Menu, is offered rather than unavailable. */
    private fun ComposeUiTest.offers(name: String): Boolean =
        SemanticsProperties.Disabled !in onNode(hasContentDescription(name) or hasText(name)).fetchSemanticsNode().config

    @Test
    fun `while the story goes on the bar offers save and the menu restart`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Menu)) }
        val expected = true to true

        // When
        val actual = offers(SAVE_THE_GAME) to offers(RESTART)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone save is offered in more`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.More), WidthClass.Phone) }
        val expected = true

        // When
        val actual = offers(SAVE_THE_GAME)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the story has ended save and restart are said to be unavailable`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("safe-road", open = PlayScreen.Open.Menu)) }
        val expected = false to false

        // When
        val actual = offers(SAVE_THE_GAME) to offers(RESTART)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing the bar's save and the menu's restart sends each up`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Menu), onSave = { pressed += SAVE }, onRestart = { pressed += RESTART }) }
        val expected = listOf(SAVE, RESTART)

        // When
        pressOnTheBar(SAVE_THE_GAME)
        onNodeWithText(RESTART).performClick()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with s and command with s each save`() = inADesktopWindow {
        // Given
        var saves = 0
        setContent { aPlay(theOldRoadAt("road"), onSave = { saves++ }) }
        val expected = 2

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.S) } }
        onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.MetaLeft) { pressKey(Key.S) } }
        waitForIdle()
        val actual = saves

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `s alone saves nothing`() = inADesktopWindow {
        // Given
        var saves = 0
        setContent { aPlay(theOldRoadAt("road"), onSave = { saves++ }) }
        val expected = 0

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.S) }
        waitForIdle()
        val actual = saves

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a saved run says so under the title`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(note = PlayScreen.Note.Saved)) }
        val expected = true

        // When
        val actual = shows("Saved")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that could not be saved says so plainly, what the saves said folded under details`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(note = PlayScreen.Note.NotSaved(DISK_FULL))) }
        val expected = listOf(true, false, true)

        // When
        val folded = listOf(shows(NOT_SAVED), shows(DISK_FULL))
        onNodeWithText(DETAILS).performClick()
        val actual = folded + shows(DISK_FULL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run whose autosave failed says so plainly under the title, what the saves said folded under details`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(note = PlayScreen.Note.AutosaveFailed(DISK_FULL))) }
        val expected = listOf(true, false, true)

        // When
        val folded = listOf(shows(AUTOSAVE_FAILED), shows(DISK_FULL))
        onNodeWithText(DETAILS).performClick()
        val actual = folded + shows(DISK_FULL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed autosave is told at once as an error`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(note = PlayScreen.Note.AutosaveFailed(DISK_FULL))) }
        val expected = LiveRegionMode.Assertive

        // When
        val actual = onNodeWithText(AUTOSAVE_FAILED).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that cannot be taken up again says why with the way back to the menu`() = inADesktopWindow {
        // Given
        var menu = 0
        setContent { aPlay(PlayScreen(cardOf(THE_OLD_ROAD), PlayScreen.Run.Refused(Notice("This save is no longer there."))), onMenu = { menu++ }) }
        val expected = true to 1

        // When
        val said = shows("This save is no longer there.")
        onNodeWithText(BACK_TO_THE_MENU).performClick()
        val actual = said to menu

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the question of starting again is put with keep playing and start again`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent {
            aPlay(
                theOldRoadAt("road", open = PlayScreen.Open.Restarting),
                onClose = { pressed += KEEP_PLAYING }, onStartAgain = { pressed += START_AGAIN },
            )
        }
        val expected = listOf(KEEP_PLAYING, START_AGAIN)

        // When
        onNodeWithText(KEEP_PLAYING).performClick()
        onNodeWithText(START_AGAIN).performClick()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the question of starting again a kept run says it stays in the saves`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Restarting).copy(kept = true)) }
        val expected = true

        // When
        val actual = onAllNodesWithText("This run stays in your saves as it stands now.", substring = true).fetchSemanticsNodes().isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the question of starting again a run not kept says where it stands is not saved`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Restarting)) }
        val expected = true

        // When
        val actual = onAllNodesWithText("Where this run stands isn't saved", substring = true).fetchSemanticsNodes().isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val DISK_FULL = "the disk is full"
    }
}
