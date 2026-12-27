package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.DETAILS
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PLAY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TURNING_HOME
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.largerBy
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.pressOnTheBar
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.table.PAINTING
import com.yonatankarp.reroll.ui.table.SHARP_PAINTING
import kotlin.test.Test

/**
 * The game screen as pictures, at a desktop's 1280 by 800, a tablet's 700 by 1000 and a phone's 400 by 860, each
 * reached through the game's own routes from the shelf, once its painting is drawn. Each is compared with its committed
 * picture when CI verifies; the pictures are made on Linux by CI only, since fonts render differently on each system.
 */
@OptIn(ExperimentalTestApi::class)
class PlayPicturesTest {
    @Test
    fun `the road on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = "play-road-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the road on a tablet`() = inATabletWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = "play-road-tablet"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the road on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = "play-road-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the road in the night scheme on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), dark = true) }
        ontoTheRoad()
        val expected = "play-road-dark-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the road in the night scheme on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), dark = true) }
        ontoTheRoad()
        val expected = "play-road-dark-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a fight with its grouped choices and a refusal on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        onNodeWithText("Run for it", substring = true).performScrollTo().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText("held fast", substring = true).fetchSemanticsNodes().isNotEmpty() }
        val expected = "play-fight-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a fight on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        val expected = "play-fight-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the road on a phone at the largest text`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = "play-road-phone-largest-text"

        // When
        largerBy(LARGEST_STEP)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an ending on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        take("Shortbow", PLAY_AGAIN)
        val expected = "play-ending-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an ending on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        take("Shortbow", PLAY_AGAIN)
        val expected = "play-ending-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the hero's death on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        take("Scimitar", PLAY_AGAIN)
        val expected = "play-death-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the party's drawer on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        val expected = "play-party-desktop"

        // When
        pressOnTheBar(PARTY)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the party's drawer on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        intoTheFight()
        val expected = "play-party-phone"

        // When
        pressOnTheBar(PARTY)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `asked whether to end the adventure early on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = "play-ends-early-desktop"

        // When
        onNodeWithText(TURNING_HOME, substring = true).performClick()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `asked whether to end the adventure early on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = "play-ends-early-phone"

        // When
        onNodeWithText(TURNING_HOME, substring = true).performClick()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `asked whether to leave a run under way on a desktop`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD)) } }
        ontoTheRoad()
        val expected = "play-leave-desktop"

        // When
        with(back) { pressBack() }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a scene with no painting of an adventure with no cover on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_LIGHTHOUSE)) }
        begin(THE_LIGHTHOUSE)
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
        take("Take the hill path", THE_AMBUSH_READS)
        val expected = "play-plate-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an adventure that cannot be played on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = WatchedStarts(opens = false)) }
        begin(THE_OLD_ROAD)
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(CANNOT_BE_PLAYED).fetchSemanticsNodes().isNotEmpty() }
        val expected = "play-refused-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an adventure that cannot be played on a phone with what is wrong unfolded`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = WatchedStarts(opens = false)) }
        begin(THE_OLD_ROAD)
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(CANNOT_BE_PLAYED).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(DETAILS).performClick()
        val expected = "play-refused-details-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private fun ComposeUiTest.begin(adventure: String) {
        onNodeWithText(titleOf(adventure)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
    }

    /** Begins a run on the old road from the shelf, and waits for the road and its painting. */
    private fun ComposeUiTest.ontoTheRoad() {
        begin(THE_OLD_ROAD)
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) && painted() }
    }

    /** Begins a run on the old road and takes the hill path into the fight. */
    private fun ComposeUiTest.intoTheFight() {
        ontoTheRoad()
        take("Take the hill path", THE_AMBUSH_READS)
    }

    private fun ComposeUiTest.take(choice: String, next: String) {
        onNodeWithText(choice, substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(next) }
        waitForIdle()
    }

    private fun ComposeUiTest.shows(text: String): Boolean =
        onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.painted(): Boolean = listOf(PAINTING, SHARP_PAINTING).any {
        onAllNodesWithTag(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }

    private companion object {
        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4
    }
}
