package com.yonatankarp.reroll.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.LEADS
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.paper
import com.yonatankarp.reroll.ui.table.PAINTING
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import com.yonatankarp.reroll.ui.table.SHARP_PAINTING
import kotlin.test.Test

/**
 * The journal as pictures, at a desktop's 1280 by 800 and a phone's 400 by 860, opened in the old road's fight, reached
 * through the game's own routes from the shelf: its story, the road's scene and then the fight's, and its leads, the
 * fight's clue new above the road's; and a story sixty lines long, its header in place over the newest lines. Each is
 * compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class JournalPicturesTest {
    private val longWalk = theOldRoadOn(
        Page.of(aWalkIntoTheFight().copy(past = List(60) { Line(Line.Kind.Scene, "Mile $it of the old road goes by.") })),
        open = PlayScreen.Open.Journal,
    )

    @Test
    fun `the journal's story on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        val expected = "journal-story-desktop"

        // When
        onNodeWithText(JOURNAL).performClick()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the journal's story on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        val expected = "journal-story-phone"

        // When
        onNodeWithText(JOURNAL).performClick()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the journal's leads on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        onNodeWithText(JOURNAL).performClick()
        val expected = "journal-leads-desktop"

        // When
        onNodeWithText(LEADS, substring = true).performClick()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the journal's leads on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        onNodeWithText(JOURNAL).performClick()
        val expected = "journal-leads-phone"

        // When
        onNodeWithText(LEADS, substring = true).performClick()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a long story in the journal on a desktop`() = inADesktopWindow {
        // Given
        val expected = "journal-long-desktop"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(longWalk) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a long story in the journal on a phone`() = onAPhone {
        // Given
        val expected = "journal-long-phone"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(longWalk, width = WidthClass.Phone) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    /** Begins a run on the old road from the shelf and takes the hill path into the fight, once the road is painted. */
    private fun ComposeUiTest.intoTheFight() {
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) {
            onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() &&
                listOf(PAINTING, SHARP_PAINTING).any { onAllNodesWithTag(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        }
        onNodeWithText("Take the hill path", substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_AMBUSH_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
    }
}
