package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.update.Checked
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.ui.fixtures.DOWNLOAD
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlannedCheck
import com.yonatankarp.reroll.ui.fixtures.RE_ROLL_1_2
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.UPDATE_INSTALLING
import com.yonatankarp.reroll.ui.fixtures.UPDATE_OFFERED
import com.yonatankarp.reroll.ui.fixtures.WatchedInstalls
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.coversDrawn
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.preferences.Preferences
import com.yonatankarp.reroll.ui.update.UpdateCases
import kotlinx.coroutines.Dispatchers
import java.util.concurrent.CountDownLatch
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The update to 1.2.0 as pictures over the shelf, at a desktop's 1280 by 800 and a phone's 400 by 860: offered, its
 * installer being fetched, and whose page could not be opened. Each is compared with its committed picture when CI verifies; the
 * pictures are made on Linux by CI only, since fonts render differently on each system.
 */
@OptIn(ExperimentalTestApi::class)
class UpdatePicturesTest {
    // An installer that never finishes while a picture is taken, let go after it so the test's worker ends.
    private val fetching = CountDownLatch(1)

    @AfterTest
    fun letTheInstallerGo() = fetching.countDown()

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.anUpdateOffered(
        installs: WatchedInstalls = WatchedInstalls(answering = fetching),
        preferences: Preferences = Preferences(),
        dark: Boolean = false,
    ) {
        setContent {
            TheGame(
                aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE),
                preferences = preferences,
                updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), installs),
                dark = dark,
                worker = Dispatchers.Default,
            )
        }
        coversDrawn(2)
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_OFFERED) }
    }

    private fun ComposeUiTest.installing(then: String) {
        onAllNodesWithText(DOWNLOAD).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(then) }
    }

    @Test
    fun `an update offered on a desktop`() = inADesktopWindow {
        // Given
        anUpdateOffered()
        val expected = "update-offered-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an update offered on a phone`() = onAPhone {
        // Given
        anUpdateOffered()
        val expected = "update-offered-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an update being installed on a desktop`() = inADesktopWindow {
        // Given
        anUpdateOffered()
        val expected = "update-installing-desktop"

        // When
        installing(then = UPDATE_INSTALLING)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an update being installed on a phone`() = onAPhone {
        // Given
        anUpdateOffered()
        val expected = "update-installing-phone"

        // When
        installing(then = UPDATE_INSTALLING)
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an update whose page could not be opened on a desktop`() = inADesktopWindow {
        // Given
        anUpdateOffered(WatchedInstalls(Installed.Failed("xdg-open was not found")))
        val expected = "update-refused-desktop"

        // When
        installing(then = "The download page couldn't be opened.")
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an update whose page could not be opened on a phone`() = onAPhone {
        // Given
        anUpdateOffered(WatchedInstalls(Installed.Failed("xdg-open was not found")))
        val expected = "update-refused-phone"

        // When
        installing(then = "The download page couldn't be opened.")
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an update offered in the night scheme on a desktop`() = inADesktopWindow {
        // Given
        anUpdateOffered(dark = true)
        val expected = "update-offered-dark-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an update offered on a phone at the largest text`() = onAPhone {
        // Given
        anUpdateOffered(preferences = Preferences(textSize = TextSize.Largest))
        val expected = "update-offered-phone-largest-text"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
