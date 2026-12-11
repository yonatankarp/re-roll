package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.ABOUT
import com.yonatankarp.reroll.ui.fixtures.SETTINGS
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PLAY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.OMENS
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.THE_FERRY
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_MILL
import com.yonatankarp.reroll.ui.fixtures.THE_ORCHARD
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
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
        waitUntil { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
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
        waitUntil { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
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
        waitUntil { onAllNodesWithText(PLAY_AGAIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(PARTY).performClick()
        waitForIdle()
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    /** Begins a run on the old road from the shelf. */
    private fun ComposeUiTest.ontoTheRoad() {
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Begins a run on the old road from the shelf and takes the hill path into the fight. */
    private fun ComposeUiTest.intoTheFight() {
        ontoTheRoad()
        onNodeWithText("Take the hill path", substring = true).performClick()
        waitUntil { onAllNodesWithText(THE_AMBUSH_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Each control whose touch area is under 48dp either way, by what it says. */
    private fun ComposeUiTest.controlsSmallerThanAFingertip(): List<String> {
        val fingertip = with(density) { 48.dp.toPx() }
        return onAllNodes(hasClickAction()).fetchSemanticsNodes()
            // A control a scrolling list cuts off is scrolled to whole, so it is as big as it is laid out; any other is
            // as big as what of it can be touched, an edge that does not scroll cutting it short.
            .filter { node ->
                val scrolled = generateSequence(node.parent) { it.parent }.any { it.scrolls() }
                val wide = if (scrolled) maxOf(node.touchBoundsInRoot.width, node.size.width.toFloat()) else node.touchBoundsInRoot.width
                val tall = if (scrolled) maxOf(node.touchBoundsInRoot.height, node.size.height.toFloat()) else node.touchBoundsInRoot.height
                wide < fingertip || tall < fingertip
            }
            .map { it.config.toString() }
    }

    /** Whether this part of the screen scrolls, up and down or across. */
    private fun SemanticsNode.scrolls(): Boolean =
        SemanticsProperties.VerticalScrollAxisRange in config || SemanticsProperties.HorizontalScrollAxisRange in config
}
