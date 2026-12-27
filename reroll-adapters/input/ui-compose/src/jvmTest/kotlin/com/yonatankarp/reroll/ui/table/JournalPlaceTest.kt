package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CLOSE
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.SAVE_THE_GAME
import com.yonatankarp.reroll.ui.fixtures.STORY
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// Where the journal sits over the game screen and what of it scrolls: after a long walk down the old road its story is
// sixty lines, and on a desktop its drawer opens below the page's heading, whose buttons stay to be pressed.
@OptIn(ExperimentalTestApi::class)
class JournalPlaceTest {
    private val longWalk = theOldRoadOn(
        Page.of(aWalkIntoTheFight().copy(past = List(60) { Line(Line.Kind.Scene, "Mile $it of the old road goes by.") })),
        open = PlayScreen.Open.Journal,
    )

    @Test
    fun `on a desktop a long story keeps the journal's close and the tab shown in view`() = inADesktopWindow {
        // Given
        setContent { aPlay(longWalk) }
        val expected = listOf(true, true)

        // When
        waitForIdle()
        val actual = listOf(onNodeWithContentDescription(CLOSE), onNodeWithText(STORY)).map { it.isDisplayed() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop a long story opens at its newest line`() = inADesktopWindow {
        // Given
        setContent { aPlay(longWalk) }
        val expected = listOf(false, true)

        // When
        waitForIdle()
        val actual = listOf(OLDEST, NEWEST).map { onNodeWithText(it, substring = true).isDisplayed() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a long story keeps the journal's close and the tab shown in view`() = onAPhone {
        // Given
        setContent { aPlay(longWalk, width = WidthClass.Phone) }
        val expected = listOf(true, true)

        // When
        waitForIdle()
        val actual = listOf(onNodeWithContentDescription(CLOSE), onNodeWithText(STORY)).map { it.isDisplayed() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a long story opens at its newest line`() = onAPhone {
        // Given
        setContent { aPlay(longWalk, width = WidthClass.Phone) }
        val expected = listOf(false, true)

        // When
        waitForIdle()
        val actual = listOf(OLDEST, NEWEST).map { onNodeWithText(it, substring = true).isDisplayed() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the journal is told to a screen reader as a pane titled journal`() = inADesktopWindow {
        // Given
        setContent { aPlay(longWalk) }
        val expected = 1

        // When
        waitForIdle()
        val actual = onAllNodes(paneTitled(JOURNAL)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the journal's button pressed while it is open puts it away`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        onNode(buttonOf(JOURNAL)).performClick()
        waitForIdle()
        val expected = 0

        // When
        onNode(buttonOf(JOURNAL)).performClick()
        waitForIdle()
        val actual = onAllNodes(paneTitled(JOURNAL)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the party's button pressed while the journal is open opens the party's drawer in its place`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        onNode(buttonOf(JOURNAL)).performClick()
        waitForIdle()
        val expected = listOf(0, 1)

        // When
        onNode(buttonOf(PARTY)).performClick()
        waitForIdle()
        val actual = listOf(JOURNAL, PARTY).map { onAllNodes(paneTitled(it)).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop save pressed while the journal is open saves the run`() = inADesktopWindow {
        // Given
        val chest = Chest()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), chest = chest) }
        beginTheOldRoad()
        onNode(buttonOf(JOURNAL)).performClick()
        waitForIdle()
        val expected = 1

        // When
        onNode(buttonOf(SAVE_THE_GAME)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { chest.saved.isNotEmpty() }
        val actual = chest.saved.size

        // Then
        assertEquals(expected, actual)
    }

    private fun paneTitled(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

    private fun buttonOf(label: String) = hasContentDescription(label) and hasClickAction()

    private fun ComposeUiTest.beginTheOldRoad() {
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(titleOf(THE_OLD_ROAD)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
    }

    private companion object {
        const val OLDEST = "Mile 0 of"
        const val NEWEST = "Mile 59 of"
    }
}
