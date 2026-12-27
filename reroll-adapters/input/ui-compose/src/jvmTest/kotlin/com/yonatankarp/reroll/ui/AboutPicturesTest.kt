package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yonatankarp.reroll.ui.fixtures.APACHE_LICENCE
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.SKIA
import com.yonatankarp.reroll.ui.fixtures.SKIAS_COPYRIGHT
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROADS_CREDITS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.begunAt
import com.yonatankarp.reroll.ui.fixtures.coversDrawn
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.largerBy
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.openAbout
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * About during a run, with the credit its content asks for, and About's licences, Skia's unfolded under its name, in the Menu's drawer at a desktop's 1280 by 800 and in its sheet on
 * a phone's 400 by 860 at the largest text. Each is compared with its committed picture when CI verifies; the pictures
 * are made on Linux by CI only, since fonts render differently on each system.
 */
@OptIn(ExperimentalTestApi::class)
class AboutPicturesTest {
    @Test
    fun `about's licences with skia's unfolded on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        val expected = "about-licences-desktop"

        // When
        openAbout()
        unfoldSkia()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `about's licences with skia's unfolded on a phone at the largest text`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        largerBy(LARGEST_STEP)
        val expected = "about-licences-phone-largest-text"

        // When
        openAbout()
        unfoldSkia()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `about during a run with the credit its content asks for on a desktop`() = inADesktopWindow {
        // Given
        begunAt(aWalkOnTheOldRoad().copy(credits = THE_OLD_ROADS_CREDITS))
        val expected = "about-credits-desktop"

        // When
        openAbout()
        settled()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `about during a run with the credit its content asks for on a phone`() = onAPhone {
        // Given
        begunAt(aWalkOnTheOldRoad().copy(credits = THE_OLD_ROADS_CREDITS))
        val expected = "about-credits-phone"

        // When
        openAbout()
        settled()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    /** Presses Skia's name in About and waits for its licence, its name scrolled to the drawer's top. */
    private fun ComposeUiTest.unfoldSkia() {
        onNodeWithText(SKIA).performScrollTo().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(SKIAS_COPYRIGHT, substring = true).fetchSemanticsNodes().isNotEmpty() }
        // Scrolled past it to About's end first, so scrolling back brings its name to the top with its text below.
        onNodeWithText(APACHE_LICENCE).performScrollTo()
        onNodeWithText(SKIA).performScrollTo()
        waitForIdle()
    }

    private companion object {
        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4
    }
}
