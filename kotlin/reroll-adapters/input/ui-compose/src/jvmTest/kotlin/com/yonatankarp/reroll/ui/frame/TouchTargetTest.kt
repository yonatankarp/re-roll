package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.update.Checked
import com.yonatankarp.reroll.ui.fixtures.ABOUT
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.BrokenListing
import com.yonatankarp.reroll.ui.fixtures.BrokenSettings
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.DELETE
import com.yonatankarp.reroll.ui.fixtures.DISK_UNREADABLE
import com.yonatankarp.reroll.ui.fixtures.KEEP_IT
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.OMENS
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PLAY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.PlannedCheck
import com.yonatankarp.reroll.ui.fixtures.RE_ROLL_1_2
import com.yonatankarp.reroll.ui.fixtures.SETTINGS
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_FERRY
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_MILL
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ORCHARD
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_IN_A_FIGHT
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TRY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.UPDATE_OFFERED
import com.yonatankarp.reroll.ui.fixtures.WatchedInstalls
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.preferences.Preferences
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import com.yonatankarp.reroll.ui.update.UpdateCases
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TouchTargetTest {
    @Test
    fun `every control of the frame and the shelf is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of a shelf that cannot be read is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        setContent { TheGame(BrokenListing(DISK_UNREADABLE)) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(TRY_AGAIN).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of a setup that cannot open its adventure is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), BrokenSettings(DISK_UNREADABLE)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(TRY_AGAIN).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of saved games that cannot be listed is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = chest) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(LOAD_A_GAME, substring = true).fetchSemanticsNodes().isNotEmpty() }
        chest.unlistable = DISK_UNREADABLE
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(TRY_AGAIN).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the frame and the open settings is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(SETTINGS).performClick()
        settled()
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the frame and the open drawer is a fingertip wide and tall on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(ABOUT).performClick()
        settled()
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the shelf's filter and its cards is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE, THE_FERRY, THE_MILL, THE_ORCHARD)) }
        settled()
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the setup is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(PACE, OMENS)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the saved games and the letter about deleting one is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(LOAD_A_GAME, substring = true).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(DELETE).fetchSemanticsNodes().isNotEmpty() }
        val onTheList = controlsSmallerThanAFingertip()
        onAllNodesWithText(DELETE).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(KEEP_IT).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = onTheList + controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the saved games is a fingertip wide and tall on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(LOAD_A_GAME, substring = true).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(DELETE).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the update offered is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), WatchedInstalls())) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(UPDATE_OFFERED).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every answer of the letter about deleting a save is a fingertip wide and tall on a phone at the largest text`() = onAPhone {
        // Given
        setContent {
            TheGame(aShelfOf(THE_OLD_ROAD), chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }, preferences = Preferences(textSize = TextSize.Largest))
        }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(LOAD_A_GAME, substring = true).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(DELETE).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText(DELETE).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(KEEP_IT).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every answer of the update offered is a fingertip wide and tall on a phone at the largest text`() = onAPhone {
        // Given
        setContent {
            TheGame(
                aShelfOf(THE_OLD_ROAD),
                preferences = Preferences(textSize = TextSize.Largest),
                updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), WatchedInstalls()),
            )
        }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(UPDATE_OFFERED).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the setup is a fingertip wide and tall on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(PACE, OMENS)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the game screen on the road is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the game screen in a fight is a fingertip wide and tall on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of an ending and the party's drawer is a fingertip wide and tall on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        onNodeWithText("Shortbow", substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(PLAY_AGAIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(PARTY).performClick()
        waitForIdle()
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of a sheet in the party's drawer, its folding rows among them, is a fingertip wide and tall`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = THE_PARTY_IN_A_FIGHT)), open = PlayScreen.Open.Party)) }
        settled()
        val expected = true to emptyList<String>()

        // When
        val folding = onAllNodes(hasClickAction() and hasStateDescription()).fetchSemanticsNodes().isNotEmpty()
        val actual = folding to controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a button an edge that does not scroll cuts in half across is smaller than a fingertip`() = inADesktopWindow {
        // Given
        // The button is laid out at its full height, and the box shows only its top half.
        setContent {
            BookTheme {
                Box(Modifier.height(HALF_A_FINGERTIP).clipToBounds()) { BookButton(CUT, {}, Modifier.wrapContentHeight(Alignment.Top, unbounded = true)) }
            }
        }
        val expected = 1

        // When
        val actual = controlsSmallerThanAFingertip().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a button an edge that does not scroll cuts in half down its length is smaller than a fingertip`() = inADesktopWindow {
        // Given
        // The button is laid out at its full width, and the box shows only its left half.
        setContent {
            BookTheme {
                Box(Modifier.width(HALF_A_FINGERTIP).clipToBounds()) { BookButton(CUT, {}, Modifier.wrapContentWidth(Alignment.Start, unbounded = true)) }
            }
        }
        val expected = 1

        // When
        val actual = controlsSmallerThanAFingertip().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a button a scrolling list cuts in half is as big as it is laid out`() = inADesktopWindow {
        // Given
        setContent {
            BookTheme { Column(Modifier.height(HALF_A_FINGERTIP).verticalScroll(rememberScrollState())) { BookButton(CUT, {}) } }
        }
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    /** Begins a run on the old road from the shelf. */
    private fun ComposeUiTest.ontoTheRoad() {
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Begins a run on the old road from the shelf and takes the hill path into the fight. */
    private fun ComposeUiTest.intoTheFight() {
        ontoTheRoad()
        onNodeWithText("Take the hill path", substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_AMBUSH_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Each control whose touch area is under 48dp either way, by what it says. */
    private fun ComposeUiTest.controlsSmallerThanAFingertip(): List<String> {
        val fingertip = with(density) { 48.dp.toPx() }
        return onAllNodes(hasClickAction()).fetchSemanticsNodes()
            // A control a scrolling list cuts off can be scrolled to whole, so it is measured as it is laid out; any other
            // is as big as what of it can be touched, an edge that does not scroll cutting it short.
            .filter { node ->
                val scrolled = generateSequence(node.parent) { it.parent }.any { it.scrolls() }
                // A touch lands on a control only inside what holds it, so its touch area stops at its holder's edges.
                val touched = node.parent?.let { node.touchBoundsInRoot.intersect(it.boundsInRoot) } ?: node.touchBoundsInRoot
                val wide = if (scrolled) maxOf(touched.width, node.size.width.toFloat()) else touched.width
                val tall = if (scrolled) maxOf(touched.height, node.size.height.toFloat()) else touched.height
                wide < fingertip || tall < fingertip
            }
            .map { it.config.toString() }
    }

    /** A control that says whether what it folds is shown, as a sheet's folding row does. */
    private fun hasStateDescription() = SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription)

    /** Whether this part of the screen scrolls, up and down or across. */
    private fun SemanticsNode.scrolls(): Boolean =
        SemanticsProperties.VerticalScrollAxisRange in config || SemanticsProperties.HorizontalScrollAxisRange in config

    private companion object {
        const val CUT = "Cut"
        val HALF_A_FINGERTIP = 24.dp
    }
}
