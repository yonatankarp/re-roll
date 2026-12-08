package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.ABOUT
import com.yonatankarp.reroll.ui.fixtures.SETTINGS
import com.yonatankarp.reroll.ui.fixtures.SOLBERA
import com.yonatankarp.reroll.ui.fixtures.SOUND
import com.yonatankarp.reroll.ui.fixtures.StretchedWindow
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.VOLUME
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

// The owner's choice for phones: one button in the bar for the sound and About, the sound at most one press away.
@OptIn(ExperimentalTestApi::class)
class SettingsTest {
    @Test
    fun `on a phone the bar holds one settings button and neither sound nor about`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = listOf(1, 0, 0)

        // When
        settled()
        val actual = listOf(SETTINGS, SOUND, ABOUT).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the bar keeps sound and about and has no settings button`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = listOf(0, 1, 1)

        // When
        settled()
        val actual = listOf(SETTINGS, SOUND, ABOUT).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet the bar keeps sound and about and has no settings button`() = inATabletWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = listOf(0, 1, 1)

        // When
        settled()
        val actual = listOf(SETTINGS, SOUND, ABOUT).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `settings open on a phone close as the window is widened and sound then opens alone`() = inADesktopWindow {
        // Given
        val window = StretchedWindow(PHONE_WIDE, HIGH)
        setContent { CompositionLocalProvider(LocalWindowInfo provides window) { TheGame(aShelfOf(THE_OLD_ROAD)) } }
        settled()
        onNodeWithText(SETTINGS).performClick()
        settled()
        // The bar's Sound, and the open drawer's title.
        val expected = listOf(0, 2)

        // When
        window.width = DESKTOP_WIDE
        settled()
        val settingsLeft = onAllNodesWithText(SETTINGS).fetchSemanticsNodes().size
        onNodeWithText(SOUND).performClick()
        settled()
        val actual = listOf(settingsLeft, onAllNodesWithText(SOUND).fetchSemanticsNodes().size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sound open on a tablet stays open as the window is widened to a desktop whose bar has the same buttons`() = inADesktopWindow {
        // Given
        val window = StretchedWindow(TABLET_WIDE, HIGH)
        setContent { CompositionLocalProvider(LocalWindowInfo provides window) { TheGame(aShelfOf(THE_OLD_ROAD)) } }
        settled()
        onNodeWithText(SOUND).performClick()
        settled()
        // The bar's Sound, and the open drawer's title.
        val expected = 2

        // When
        window.width = DESKTOP_WIDE
        settled()
        val actual = onAllNodesWithText(SOUND).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone settings shows the volume with no further press`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = true

        // When
        onNodeWithText(SETTINGS).performClick()
        settled()
        val actual = onNodeWithContentDescription(VOLUME).isDisplayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone about is in the settings sheet below the sound`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = true

        // When
        onNodeWithText(SETTINGS).performClick()
        settled()
        val actual = onNodeWithText(SOLBERA, substring = true).getUnclippedBoundsInRoot().top >
            onNodeWithContentDescription(VOLUME).getUnclippedBoundsInRoot().bottom

        // Then
        assertEquals(expected, actual)
    }
}

/** A phone's width and a desktop window's, in pixels at the tests' one pixel to a dp, and a height either fits. */
private const val PHONE_WIDE = 400
private const val TABLET_WIDE = 700
private const val DESKTOP_WIDE = 1280
private const val HIGH = 800
