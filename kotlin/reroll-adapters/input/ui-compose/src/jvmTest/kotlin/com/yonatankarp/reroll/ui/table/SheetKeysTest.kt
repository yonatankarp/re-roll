package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.SAVE
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_IN_A_FIGHT
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.focusedLabel
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import kotlin.test.Test
import kotlin.test.assertEquals

// The party's sheets opened and put away by Ctrl+I, or ⌘I on a Mac, on the old road, and the keys of the page read in
// their drawer, Corin Vale's party beside the road.
@OptIn(ExperimentalTestApi::class)
class SheetKeysTest {
    private val theSheetsOpen = theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = THE_PARTY_IN_A_FIGHT)), open = PlayScreen.Open.Party)

    @Test
    fun `ctrl with i and command with i on the page each send up the party's sheets`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadAt("road"), onParty = { pressed += PARTY }) }
        val expected = listOf(PARTY, PARTY)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.I) } }
        onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.MetaLeft) { pressKey(Key.I) } }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `i alone sends up nothing`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadAt("road"), onParty = { pressed += PARTY }) }
        val expected = emptyList<String>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.I) }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party's drawer takes the keyboard to the sheet it shows as it opens`() = inADesktopWindow {
        // Given
        setContent { aPlay(theSheetsOpen.copy(sheet = ActorId("companion-1"))) }
        val expected = listOf("Tobin")

        // When
        waitForIdle()
        val actual = focusedLabel()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with i in the open drawer sends up that it is to be put away`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theSheetsOpen, onParty = { pressed += PARTY }) }
        waitForIdle()
        val expected = listOf(PARTY)

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.I) } }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with j in the open drawer sends up the journal`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theSheetsOpen, onJournal = { pressed += JOURNAL }) }
        waitForIdle()
        val expected = listOf(JOURNAL)

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.J) } }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with s in the open drawer sends up a save`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theSheetsOpen, onSave = { pressed += SAVE }) }
        waitForIdle()
        val expected = listOf(SAVE)

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.S) } }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with i in the open journal sends up the party's sheets`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadOn(Page.of(aWalkIntoTheFight()), open = PlayScreen.Open.Journal), onParty = { pressed += PARTY }) }
        waitForIdle()
        val expected = listOf(PARTY)

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.I) } }
        waitForIdle()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the page takes the keyboard back as the party's drawer is put away, so its number keys pick again`() = inADesktopWindow {
        // Given
        val picked = mutableListOf<Option.Id>()
        var screen by mutableStateOf(theSheetsOpen)
        setContent { aPlay(screen, onChoose = { picked += it.option }) }
        waitForIdle()
        val expected = listOf(UP_THE_HILL)

        // When
        screen = screen.copy(open = null)
        waitForIdle()
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = picked

        // Then
        assertEquals(expected, actual)
    }
}
