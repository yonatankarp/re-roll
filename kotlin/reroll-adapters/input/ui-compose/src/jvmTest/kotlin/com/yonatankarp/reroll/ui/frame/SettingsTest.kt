package com.yonatankarp.reroll.ui.frame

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
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.VOLUME
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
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
