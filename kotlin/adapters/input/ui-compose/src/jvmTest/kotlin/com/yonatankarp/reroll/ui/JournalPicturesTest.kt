package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.LEADS
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.table.PAINTING
import com.yonatankarp.reroll.ui.table.WHOLE_PAINTING
import kotlin.test.Test

/**
 * The journal as pictures, at a desktop's 1280 by 800 and a phone's 400 by 860, opened in the old road's fight, reached
 * through the game's own routes from the shelf: its story, the road's scene and then the fight's, and its leads, the
 * fight's clue new above the road's. Each is compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class JournalPicturesTest {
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

    /** Begins a run on the old road from the shelf and takes the hill path into the fight, once the road is painted. */
    private fun ComposeUiTest.intoTheFight() {
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil {
            onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() &&
                listOf(PAINTING, WHOLE_PAINTING).any { onAllNodesWithTag(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        }
        onNodeWithText("Take the hill path", substring = true).performClick()
        waitUntil { onAllNodesWithText(THE_AMBUSH_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
    }
}
